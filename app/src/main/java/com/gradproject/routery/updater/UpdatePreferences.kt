package com.gradproject.routery.updater

import android.content.Context
import com.gradproject.routery.BuildConfig

class UpdatePreferences(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getUpdateUrl(): String {
        val saved = prefs.getString(KEY_UPDATE_URL, null)
        return if (!saved.isNullOrBlank()) saved else BuildConfig.DEFAULT_UPDATE_URL
    }

    fun setUpdateUrl(url: String) {
        prefs.edit().putString(KEY_UPDATE_URL, url.trim()).apply()
    }

    fun isAutoCheckEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_CHECK, true)

    fun setAutoCheckEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CHECK, enabled).apply()
    }

    fun getLastCheckedAt(): Long? {
        val value = prefs.getLong(KEY_LAST_CHECKED_AT, -1L)
        return if (value > 0L) value else null
    }

    fun setLastCheckedAt(timestampMs: Long) {
        prefs.edit().putLong(KEY_LAST_CHECKED_AT, timestampMs).apply()
    }

    companion object {
        private const val PREFS_NAME = "medoo_update_prefs"
        private const val KEY_UPDATE_URL = "update_url"
        private const val KEY_AUTO_CHECK = "auto_check_enabled"
        private const val KEY_LAST_CHECKED_AT = "last_checked_at"
    }
}
