package com.gradproject.routery.drivers

import com.gradproject.routery.model.ConnectedDevice
import com.gradproject.routery.model.ConnectionType
import com.gradproject.routery.model.DslInfo
import com.gradproject.routery.model.OperationResult
import com.gradproject.routery.model.RouterVendor
import com.gradproject.routery.model.WifiConfig
import com.gradproject.routery.network.OuiVendorLookup
import kotlinx.coroutines.delay

/**
 * Full realistic in-memory router simulator for Graduation Project Defense.
 * Allows testing every screen, MAC block, Wi-Fi change, DNS update, and reboot
 * safely without needing a physical router connected.
 */
class MockRouterDriver : RouterDriver {
    override val vendor: RouterVendor = RouterVendor.DEMO

    private var dslInfo = DslInfo(
        routerModel = "Huawei DN8245V-56 (محاكي)",
        lineType = "VDSL2 Super Vectoring",
        status = "متصل",
        uptime = "4 أيام و 12 ساعة",
        actualDownMbps = 32.4,
        actualUpMbps = 3.1,
        maxDownMbps = 68.5,
        maxUpMbps = 14.2,
        snrDownDb = 16.4,
        snrUpDb = 18.9,
        attenuationDownDb = 12.1,
        crcErrors = 14,
        wanIp = "156.210.44.118",
        dnsPrimary = "1.1.1.1",
        dnsSecondary = "1.0.0.1"
    )

    private val devices = mutableListOf(
        ConnectedDevice(
            id = "dev-1",
            hostname = "My-Android-Phone",
            alias = "موبايلي الشخصي",
            ip = "192.168.1.5",
            mac = "D8:68:C3:11:22:33",
            vendor = OuiVendorLookup.lookup("D8:68:C3:11:22:33"),
            connectionType = ConnectionType.WIFI_5,
            signalDbm = -44,
            isBlocked = false,
            isCurrentDevice = true
        ),
        ConnectedDevice(
            id = "dev-2",
            hostname = "Mido-PC",
            alias = "جهاز الكمبيوتر",
            ip = "192.168.1.10",
            mac = "A4:4C:C8:55:66:77",
            vendor = OuiVendorLookup.lookup("A4:4C:C8:55:66:77"),
            connectionType = ConnectionType.ETHERNET,
            signalDbm = null,
            isBlocked = false
        ),
        ConnectedDevice(
            id = "dev-3",
            hostname = "Redmi-Note-13",
            ip = "192.168.1.14",
            mac = "64:CC:2E:88:99:AA",
            vendor = OuiVendorLookup.lookup("64:CC:2E:88:99:AA"),
            connectionType = ConnectionType.WIFI_24,
            signalDbm = -58,
            isBlocked = false
        ),
        ConnectedDevice(
            id = "dev-4",
            hostname = "Unknown-Device",
            ip = "192.168.1.22",
            mac = "9C:28:EF:12:34:56",
            vendor = OuiVendorLookup.lookup("9C:28:EF:12:34:56"),
            connectionType = ConnectionType.WIFI_24,
            signalDbm = -76,
            isBlocked = false
        ),
        ConnectedDevice(
            id = "dev-5",
            hostname = "Smart-TV-Living",
            alias = "شاشة الصالة",
            ip = "192.168.1.30",
            mac = "00:1A:2B:AA:BB:CC",
            vendor = OuiVendorLookup.lookup("00:1A:2B:AA:BB:CC"),
            connectionType = ConnectionType.WIFI_5,
            signalDbm = -61,
            isBlocked = true
        )
    )

    private val wifiConfigs = mutableListOf(
        WifiConfig(
            band = "2.4GHz",
            enabled = true,
            ssid = "Home_Network_2.4G",
            password = "StrongPassword@2026",
            hidden = false,
            channel = "Auto (6)",
            encryption = "WPA2-PSK",
            maxClients = 16
        ),
        WifiConfig(
            band = "5GHz",
            enabled = true,
            ssid = "Home_Network_5G",
            password = "StrongPassword@2026",
            hidden = false,
            channel = "36",
            encryption = "WPA2/WPA3",
            maxClients = 16
        )
    )

    override suspend fun login(gatewayIp: String, username: String, password: String): OperationResult<Boolean> {
        delay(500)
        return OperationResult.Success(true, "تم الدخول للوضع التجريبي بنجاح")
    }

    override suspend fun getDslInfo(): OperationResult<DslInfo> {
        delay(350)
        return OperationResult.Success(dslInfo)
    }

    override suspend fun getConnectedDevices(localIp: String?): OperationResult<List<ConnectedDevice>> {
        delay(300)
        return OperationResult.Success(devices.toList())
    }

    override suspend fun setDeviceBlocked(mac: String, blocked: Boolean): OperationResult<Boolean> {
        delay(350)
        val idx = devices.indexOfFirst { it.mac.equals(mac, ignoreCase = true) }
        if (idx == -1) return OperationResult.Error("الجهاز غير موجود")
        if (devices[idx].isCurrentDevice && blocked) {
            return OperationResult.Error("لا يمكن حظر الجهاز الذي تستخدمه حاليًا")
        }
        devices[idx] = devices[idx].copy(isBlocked = blocked)
        val msg = if (blocked) "تم حظر الجهاز بنجاح" else "تم إلغاء حظر الجهاز"
        return OperationResult.Success(true, msg)
    }

    override suspend fun getWifiConfigs(): OperationResult<List<WifiConfig>> {
        delay(250)
        return OperationResult.Success(wifiConfigs.toList())
    }

    override suspend fun updateWifiConfig(config: WifiConfig): OperationResult<Boolean> {
        delay(450)
        val idx = wifiConfigs.indexOfFirst { it.band == config.band }
        if (idx != -1) wifiConfigs[idx] = config
        return OperationResult.Success(true, "تم حفظ إعدادات شبكة ${config.band} بنجاح")
    }

    override suspend fun setDns(primary: String, secondary: String): OperationResult<Boolean> {
        delay(350)
        dslInfo = dslInfo.copy(dnsPrimary = primary, dnsSecondary = secondary)
        return OperationResult.Success(true, "تم تطبيق DNS الجديد ($primary)")
    }

    override suspend fun reboot(): OperationResult<Boolean> {
        delay(700)
        dslInfo = dslInfo.copy(uptime = "0 دقائق (تمت إعادة التشغيل)")
        return OperationResult.Success(true, "تم إرسال أمر إعادة تشغيل الراوتر")
    }
}
