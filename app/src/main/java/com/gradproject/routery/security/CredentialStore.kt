package com.gradproject.routery.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.gradproject.routery.model.RouterVendor

class CredentialStore(context: Context) {

    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "routery_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Exception) {
        // Fallback only if Keystore fails on an emulator image
        context.getSharedPreferences("routery_fallback_prefs", Context.MODE_PRIVATE)
    }

    fun saveLogin(gateway: String, username: String, password: String, vendor: RouterVendor) {
        prefs.edit()
            .putString(KEY_GATEWAY, gateway)
            .putString(KEY_USERNAME, username)
            .putString(KEY_PASSWORD, password)
            .putString(KEY_VENDOR, vendor.name)
            .apply()
    }

    fun getGateway(): String? = prefs.getString(KEY_GATEWAY, null)
    fun getUsername(): String = prefs.getString(KEY_USERNAME, "admin") ?: "admin"
    fun getPassword(): String = prefs.getString(KEY_PASSWORD, "") ?: ""
    fun getVendor(): RouterVendor {
        val raw = prefs.getString(KEY_VENDOR, RouterVendor.AUTO.name)
        return runCatching { RouterVendor.valueOf(raw ?: RouterVendor.AUTO.name) }
            .getOrDefault(RouterVendor.AUTO)
    }

    fun saveDeviceAlias(mac: String, alias: String) {
        val normalized = mac.uppercase().trim()
        prefs.edit().putString("$KEY_ALIAS_PREFIX$normalized", alias.trim()).apply()
    }

    fun getDeviceAlias(mac: String): String? {
        val normalized = mac.uppercase().trim()
        return prefs.getString("$KEY_ALIAS_PREFIX$normalized", null)
    }

    fun clearCredentials() {
        prefs.edit()
            .remove(KEY_PASSWORD)
            .apply()
    }

    companion object {
        private const val KEY_GATEWAY = "gateway_ip"
        private const val KEY_USERNAME = "router_username"
        private const val KEY_PASSWORD = "router_password"
        private const val KEY_VENDOR = "router_vendor"
        private const val KEY_ALIAS_PREFIX = "alias_"
    }
}
