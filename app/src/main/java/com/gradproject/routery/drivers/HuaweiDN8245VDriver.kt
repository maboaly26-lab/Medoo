package com.gradproject.routery.drivers

import com.gradproject.routery.model.ConnectedDevice
import com.gradproject.routery.model.DslInfo
import com.gradproject.routery.model.OperationResult
import com.gradproject.routery.model.RouterVendor
import com.gradproject.routery.model.WifiConfig
import com.gradproject.routery.network.LocalHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest

/**
 * Driver adapter for Huawei HG/DG/DN series (e.g., DN8245V, DG8045, HG630V2).
 * Uses local HTTP/JSON API patterns with SHA-256 password hashing & CSRF token.
 * Note: Exact endpoint paths can vary slightly by ISP firmware version (WE / Orange / Etisalat).
 */
class HuaweiDN8245VDriver : RouterDriver {
    override val vendor: RouterVendor = RouterVendor.HUAWEI
    private val client = LocalHttpClient.create()
    private var baseUrl: String = "http://192.168.1.1"
    private var csrfToken: String = ""

    override suspend fun login(gatewayIp: String, username: String, password: String): OperationResult<Boolean> =
        withContext(Dispatchers.IO) {
            baseUrl = "http://$gatewayIp"
            try {
                // Step 1: Fetch login page to obtain CSRF token (if required by firmware)
                val homeReq = Request.Builder().url("$baseUrl/").get().build()
                val body = client.newCall(homeReq).execute().use { it.body?.string().orEmpty() }
                csrfToken = extractCsrfToken(body)

                // Step 2: Hash password (Huawei VDSL firmware pattern)
                val hashed = sha256Hex(username + base64(sha256Hex(password)) + csrfToken)
                val payload = """{"UserName":"$username","Password":"$hashed","csrf_token":"$csrfToken"}"""
                val req = Request.Builder()
                    .url("$baseUrl/api/system/user_login")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        OperationResult.Success(true, "تم الاتصال براوتر Huawei")
                    } else {
                        OperationResult.Error("فشل تسجيل الدخول (${resp.code}). تأكد من بيانات الراوتر أو فعّل الوضع التجريبي.")
                    }
                }
            } catch (e: Exception) {
                OperationResult.Error("تعذّر الوصول للراوتر على $gatewayIp (${e.localizedMessage ?: "خطأ شبكة"})", e)
            }
        }

    override suspend fun getDslInfo(): OperationResult<DslInfo> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder().url("$baseUrl/api/ntwk/dsl_info").get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext OperationResult.Error("تعذّر قراءة بيانات DSL من هذا الإصدار")
                }
                // Parse JSON response according to firmware fields
                OperationResult.Error("تم استلام الرد — يتطلب مطابقة حقول الفيرموير الخاص بموديلك")
            }
        } catch (e: Exception) {
            OperationResult.Error("خطأ أثناء جلب بيانات الخط", e)
        }
    }

    override suspend fun getConnectedDevices(localIp: String?): OperationResult<List<ConnectedDevice>> =
        withContext(Dispatchers.IO) {
            OperationResult.Error("استخدم الوضع التجريبي للعرض أو اربط JSON parser لفيرموير موديلك")
        }

    override suspend fun setDeviceBlocked(mac: String, blocked: Boolean): OperationResult<Boolean> =
        withContext(Dispatchers.IO) {
            OperationResult.Error("عملية MAC Filter تتطلب جلسة نشطة على راوتر Huawei مدعوم")
        }

    override suspend fun getWifiConfigs(): OperationResult<List<WifiConfig>> =
        OperationResult.Error("تعذّر جلب إعدادات الواي فاي مباشرة بدون جلسة Huawei نشطة")

    override suspend fun updateWifiConfig(config: WifiConfig): OperationResult<Boolean> =
        OperationResult.Error("تعذّر تحديث الواي فاي على هذا الفيرموير")

    override suspend fun setDns(primary: String, secondary: String): OperationResult<Boolean> =
        OperationResult.Error("تغيير DNS يتطلب جلسة نشطة وصلاحيات Admin")

    override suspend fun reboot(): OperationResult<Boolean> =
        OperationResult.Error("إعادة التشغيل تتطلب جلسة نشطة")

    private fun extractCsrfToken(html: String): String {
        val regex = Regex("""name="csrf_token"\s+content="([^"]+)"""")
        return regex.find(html)?.groupValues?.getOrNull(1).orEmpty()
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun base64(input: String): String =
        android.util.Base64.encodeToString(input.toByteArray(), android.util.Base64.NO_WRAP)
}
