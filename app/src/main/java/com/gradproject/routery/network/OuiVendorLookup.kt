package com.gradproject.routery.network

object OuiVendorLookup {
    private val prefixMap = mapOf(
        "A4:5E:60" to "Apple",
        "F0:18:98" to "Apple",
        "3C:06:30" to "Apple",
        "D8:68:C3" to "Samsung",
        "84:25:DB" to "Samsung",
        "5C:3C:27" to "Samsung",
        "64:CC:2E" to "Xiaomi",
        "28:6C:07" to "Xiaomi",
        "50:64:2B" to "Xiaomi",
        "48:46:FB" to "Huawei",
        "00:E0:FC" to "Huawei",
        "EC:CB:30" to "Huawei",
        "9C:28:EF" to "Oppo",
        "2C:26:5F" to "Realme",
        "50:C7:BF" to "TP-Link",
        "EC:08:6B" to "TP-Link",
        "00:1A:2B" to "Sony",
        "34:E6:AD" to "Dell",
        "A4:4C:C8" to "Intel",
        "B8:27:EB" to "Raspberry Pi",
        "00:0C:29" to "VMware"
    )

    fun lookup(mac: String): String {
        val clean = mac.uppercase().replace("-", ":").trim()
        if (clean.length < 8) return "جهاز غير معروف"
        val prefix = clean.substring(0, 8)
        return prefixMap[prefix] ?: "جهاز شبكة"
    }
}
