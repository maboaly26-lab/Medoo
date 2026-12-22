package com.gradproject.routery.drivers

import com.gradproject.routery.model.ConnectedDevice
import com.gradproject.routery.model.DslInfo
import com.gradproject.routery.model.OperationResult
import com.gradproject.routery.model.RouterVendor
import com.gradproject.routery.model.WifiConfig
import com.gradproject.routery.network.LocalHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

/**
 * Driver adapter skeleton for ZTE ZXHN series (H188A, H168N, F670L).
 * Uses local HTTP form/session-token pattern common on ZTE ISP routers.
 */
class ZteH188ADriver : RouterDriver {
    override val vendor: RouterVendor = RouterVendor.ZTE
    private val client = LocalHttpClient.create()
    private var baseUrl: String = "http://192.168.1.1"

    override suspend fun login(gatewayIp: String, username: String, password: String): OperationResult<Boolean> =
        withContext(Dispatchers.IO) {
            baseUrl = "http://$gatewayIp"
            try {
                val req = Request.Builder().url("$baseUrl/").get().build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        OperationResult.Error("تم اكتشاف استجابة ZTE — يُرجى ضبط حقول تسجيل الدخول لفيرموير الموديل أو استخدام الوضع التجريبي")
                    } else {
                        OperationResult.Error("فشل الاتصال براوتر ZTE (${resp.code})")
                    }
                }
            } catch (e: Exception) {
                OperationResult.Error("تعذّر الوصول للراوتر على $gatewayIp", e)
            }
        }

    override suspend fun getDslInfo(): OperationResult<DslInfo> =
        OperationResult.Error("غير مدعوم بدون جلسة ZTE نشطة")

    override suspend fun getConnectedDevices(localIp: String?): OperationResult<List<ConnectedDevice>> =
        OperationResult.Error("غير مدعوم بدون جلسة ZTE نشطة")

    override suspend fun setDeviceBlocked(mac: String, blocked: Boolean): OperationResult<Boolean> =
        OperationResult.Error("غير مدعوم بدون جلسة ZTE نشطة")

    override suspend fun getWifiConfigs(): OperationResult<List<WifiConfig>> =
        OperationResult.Error("غير مدعوم بدون جلسة ZTE نشطة")

    override suspend fun updateWifiConfig(config: WifiConfig): OperationResult<Boolean> =
        OperationResult.Error("غير مدعوم بدون جلسة ZTE نشطة")

    override suspend fun setDns(primary: String, secondary: String): OperationResult<Boolean> =
        OperationResult.Error("غير مدعوم بدون جلسة ZTE نشطة")

    override suspend fun reboot(): OperationResult<Boolean> =
        OperationResult.Error("غير مدعوم بدون جلسة ZTE نشطة")
}
