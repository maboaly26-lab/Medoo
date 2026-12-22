package com.gradproject.routery.updater

data class UpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val releaseNotes: String = "",
    val sha256: String? = null,
    val mandatory: Boolean = false,
    val publishedAt: String? = null,
    val fileSizeBytes: Long? = null
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(val manifest: UpdateManifest) : UpdateCheckResult()
    data class UpToDate(val latestVersionName: String) : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

data class UpdateUiState(
    val currentVersionName: String = "1.0.0",
    val currentVersionCode: Int = 1,
    val updateUrl: String = "",
    val autoCheckEnabled: Boolean = true,
    val isChecking: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f, // 0f..1f, negative means indeterminate
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val availableUpdate: UpdateManifest? = null,
    val downloadedApkPath: String? = null,
    val needsInstallPermission: Boolean = false,
    val showUpdateDialog: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val lastCheckedAt: Long? = null
)
