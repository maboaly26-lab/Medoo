package com.gradproject.routery.drivers

import com.gradproject.routery.model.RouterVendor
import com.gradproject.routery.network.LocalHttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

object RouterDriverFactory {

    fun create(vendor: RouterVendor): RouterDriver {
        return when (vendor) {
            RouterVendor.DEMO -> MockRouterDriver()
            RouterVendor.HUAWEI -> HuaweiDN8245VDriver()
            RouterVendor.ZTE -> ZteH188ADriver()
            else -> HuaweiDN8245VDriver()
        }
    }

    /**
     * Fingerprints the router login page HTML/headers to guess the vendor automatically.
     */
    suspend fun autoDetectVendor(gatewayIp: String): RouterVendor = withContext(Dispatchers.IO) {
        try {
            val client = LocalHttpClient.create()
            val req = Request.Builder().url("http://$gatewayIp/").get().build()
            client.newCall(req).execute().use { resp ->
                val html = resp.body?.string().orEmpty().lowercase()
                when {
                    html.contains("huawei") || html.contains("dn8245") || html.contains("hg630") -> RouterVendor.HUAWEI
                    html.contains("zte") || html.contains("zxhn") || html.contains("h188a") -> RouterVendor.ZTE
                    html.contains("tp-link") || html.contains("tplink") -> RouterVendor.TP_LINK
                    html.contains("zyxel") -> RouterVendor.ZYXEL
                    else -> RouterVendor.GENERIC
                }
            }
        } catch (_: Exception) {
            RouterVendor.GENERIC
        }
    }
}
