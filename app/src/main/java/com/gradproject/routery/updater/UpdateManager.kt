package com.gradproject.routery.updater

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Handles remote OTA update checks, verified HTTPS APK downloads, integrity validation,
 * and handoff to Android's package installer.
 *
 * Uses a standard TLS-verifying OkHttpClient (never LocalHttpClient) because remote APKs
 * are executable payloads fetched over the internet.
 */
class UpdateManager(private val context: Context) {

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val updatesDir: File
        get() = File(context.cacheDir, "updates").apply { mkdirs() }

    fun normalizeUpdateUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null
        if (!trimmed.startsWith("https://", ignoreCase = true)) return null

        // Convert plain GitHub repo URLs to the latest release API endpoint automatically
        val githubRepoRegex = Regex(
            """^https://github\.com/([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+?)(?:\.git)?(?:/releases(?:/latest)?)?/?$""",
            RegexOption.IGNORE_CASE
        )
        val match = githubRepoRegex.matchEntire(trimmed)
        if (match != null) {
            val owner = match.groupValues[1]
            val repo = match.groupValues[2]
            return "https://api.github.com/repos/$owner/$repo/releases/latest"
        }
        return trimmed
    }

    suspend fun checkForUpdates(
        rawUrl: String,
        currentVersionCode: Int,
        currentVersionName: String
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return@withContext UpdateCheckResult.Error("لم يتم تحديد رابط التحديث بعد.")
        }
        val normalizedUrl = normalizeUpdateUrl(trimmed)
            ?: return@withContext UpdateCheckResult.Error("يجب أن يبدأ رابط التحديث بـ https:// لأسباب أمنية.")

        try {
            val request = Request.Builder()
                .url(normalizedUrl)
                .header("Accept", "application/vnd.github+json, application/json")
                .header("User-Agent", "Medoo-Updater/$currentVersionName")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.request.url.isHttps) {
                    return@withContext UpdateCheckResult.Error("تم رفض الاتصال لأن السيرفر حوّل الطلب إلى رابط غير مشفّر.")
                }
                if (response.code == 404) {
                    return@withContext UpdateCheckResult.Error("لم يتم العثور على إصدار منشور أو ملف تحديث على هذا الرابط (404).")
                }
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckResult.Error("تعذّر التحقق من التحديثات (HTTP ${response.code}).")
                }

                val body = response.body?.string()?.trim().orEmpty()
                if (body.isEmpty()) {
                    return@withContext UpdateCheckResult.Error("استجابة فارغة من رابط التحديث.")
                }

                val json = JSONObject(body)
                val parsed = if (json.has("tag_name") && json.has("assets")) {
                    parseGitHubRelease(json, currentVersionCode, currentVersionName)
                } else {
                    parseCustomManifest(json, currentVersionCode, currentVersionName)
                }

                parsed
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UpdateCheckResult.Error("تعذّر الاتصال بسيرفر التحديثات: ${e.localizedMessage ?: "خطأ غير معروف"}")
        }
    }

    private fun parseGitHubRelease(
        json: JSONObject,
        currentVersionCode: Int,
        currentVersionName: String
    ): UpdateCheckResult {
        val tagName = json.optString("tag_name").trim()
        val versionName = tagName.removePrefix("v").removePrefix("V").ifBlank { tagName }
        val notes = json.optString("body").trim()
        val publishedAt = json.optString("published_at").ifBlank { null }
        val assets = json.optJSONArray("assets")
            ?: return UpdateCheckResult.Error("لا توجد ملفات مرفقة في أحدث إصدار على GitHub.")

        var bestAsset: JSONObject? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name")
            if (name.endsWith(".apk", ignoreCase = true)) {
                val lower = name.lowercase()
                if (bestAsset == null ||
                    lower.contains("medoo") ||
                    (lower.contains("release") && !bestAsset.optString("name").lowercase().contains("medoo"))
                ) {
                    bestAsset = asset
                }
            }
        }

        val apkAsset = bestAsset
            ?: return UpdateCheckResult.Error("أحدث إصدار ($tagName) لا يحتوي على ملف APK.")

        val apkUrl = apkAsset.optString("browser_download_url").trim()
        if (!apkUrl.startsWith("https://", ignoreCase = true)) {
            return UpdateCheckResult.Error("رابط ملف الـ APK غير آمن (يجب أن يكون https://).")
        }

        val rawDigest = apkAsset.optString("digest").trim()
        val sha256 = rawDigest.removePrefix("sha256:").takeIf {
            it.matches(Regex("^[0-9a-fA-F]{64}$"))
        }

        val bodyVersionCode = Regex("""versionCode\s*[:=]\s*(\d+)""", RegexOption.IGNORE_CASE)
            .find(notes)
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()

        val mandatory = notes.contains("[mandatory]", ignoreCase = true) ||
            notes.contains("تحديث إجباري")

        val isNewer = when {
            bodyVersionCode != null -> bodyVersionCode > currentVersionCode
            else -> compareVersions(versionName, currentVersionName) > 0
        }

        if (!isNewer) {
            return UpdateCheckResult.UpToDate(versionName.ifBlank { currentVersionName })
        }

        val size = apkAsset.optLong("size", -1L).takeIf { it > 0L }
        val manifest = UpdateManifest(
            versionCode = bodyVersionCode ?: (currentVersionCode + 1),
            versionName = versionName.ifBlank { tagName },
            apkUrl = apkUrl,
            releaseNotes = notes.replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL), "").trim(),
            sha256 = sha256,
            mandatory = mandatory,
            publishedAt = publishedAt,
            fileSizeBytes = size
        )
        return UpdateCheckResult.UpdateAvailable(manifest)
    }

    private fun parseCustomManifest(
        json: JSONObject,
        currentVersionCode: Int,
        currentVersionName: String
    ): UpdateCheckResult {
        val hasVersionCode = json.has("versionCode") && !json.isNull("versionCode")
        val remoteVersionCode = if (hasVersionCode) json.optInt("versionCode", -1) else -1
        val remoteVersionName = json.optString("versionName").trim()
            .ifBlank { if (remoteVersionCode > 0) "v$remoteVersionCode" else "" }

        val apkUrl = listOf("apkUrl", "downloadUrl", "url")
            .firstNotNullOfOrNull { key -> json.optString(key).trim().takeIf { it.isNotEmpty() } }
            ?: return UpdateCheckResult.Error("ملف التحديث لا يحتوي على رابط تحميل (apkUrl).")

        if (!apkUrl.startsWith("https://", ignoreCase = true)) {
            return UpdateCheckResult.Error("رابط ملف الـ APK غير آمن (يجب أن يبدأ بـ https://).")
        }

        val notes = listOf("releaseNotes", "changelog", "notes")
            .firstNotNullOfOrNull { key -> json.optString(key).trim().takeIf { it.isNotEmpty() } }
            .orEmpty()

        val sha256 = json.optString("sha256").trim()
            .removePrefix("sha256:")
            .takeIf { it.matches(Regex("^[0-9a-fA-F]{64}$")) }

        val mandatory = json.optBoolean("mandatory", false)
        val publishedAt = json.optString("publishedAt").trim().ifBlank { null }
        val fileSizeBytes = json.optLong("fileSizeBytes", -1L).takeIf { it > 0L }

        val isNewer = when {
            remoteVersionCode > 0 -> remoteVersionCode > currentVersionCode
            remoteVersionName.isNotBlank() -> compareVersions(remoteVersionName, currentVersionName) > 0
            else -> return UpdateCheckResult.Error("ملف التحديث لا يحتوي على versionCode أو versionName.")
        }

        if (!isNewer) {
            return UpdateCheckResult.UpToDate(remoteVersionName.ifBlank { currentVersionName })
        }

        val manifest = UpdateManifest(
            versionCode = if (remoteVersionCode > 0) remoteVersionCode else (currentVersionCode + 1),
            versionName = remoteVersionName.ifBlank { "$remoteVersionCode" },
            apkUrl = apkUrl,
            releaseNotes = notes,
            sha256 = sha256,
            mandatory = mandatory,
            publishedAt = publishedAt,
            fileSizeBytes = fileSizeBytes
        )
        return UpdateCheckResult.UpdateAvailable(manifest)
    }

    suspend fun downloadApk(
        manifest: UpdateManifest,
        onProgress: (downloaded: Long, total: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!manifest.apkUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("يجب تحميل التحديث عبر HTTPS فقط."))
        }

        val targetFile = File(updatesDir, "medoo-update-${manifest.versionCode}.apk")
        val partFile = File(updatesDir, "medoo-update-${manifest.versionCode}.apk.part")

        try {
            // Remove stale partial download
            if (partFile.exists()) partFile.delete()

            val request = Request.Builder()
                .url(manifest.apkUrl)
                .header("User-Agent", "Medoo-Updater/${manifest.versionName}")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.request.url.isHttps) {
                    return@withContext Result.failure(SecurityException("تم رفض التحويل إلى رابط غير مشفّر."))
                }
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("فشل تنزيل التحديث (HTTP ${response.code})."))
                }

                val body = response.body
                    ?: return@withContext Result.failure(IllegalStateException("استجابة التحميل فارغة."))

                val totalBytes = body.contentLength().takeIf { it > 0L } ?: (manifest.fileSizeBytes ?: -1L)
                var downloaded = 0L
                var lastEmit = 0L

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read

                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 120L || (totalBytes > 0L && downloaded >= totalBytes)) {
                                lastEmit = now
                                onProgress(downloaded, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }

                onProgress(downloaded, if (totalBytes > 0L) totalBytes else downloaded)
            }

            if (!partFile.exists() || partFile.length() < 4L) {
                partFile.delete()
                return@withContext Result.failure(IllegalStateException("ملف التحديث غير مكتمل أو تالف."))
            }

            // Basic ZIP/APK magic header check ("PK\x03\x04")
            if (!hasZipHeader(partFile)) {
                partFile.delete()
                return@withContext Result.failure(IllegalStateException("الملف المحمّل ليس ملف APK صالحًا."))
            }

            // Optional SHA-256 verification
            if (!manifest.sha256.isNullOrBlank()) {
                val actualHash = computeSha256(partFile)
                if (!actualHash.equals(manifest.sha256, ignoreCase = true)) {
                    partFile.delete()
                    return@withContext Result.failure(
                        SecurityException("فشل التحقق من سلامة الملف (SHA-256 غير مطابق).")
                    )
                }
            }

            // Verify APK archive metadata and matching package name
            val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageArchiveInfo(
                    partFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageArchiveInfo(partFile.absolutePath, 0)
            }
            if (archiveInfo == null) {
                partFile.delete()
                return@withContext Result.failure(IllegalStateException("تعذّر قراءة حزمة التحديث. تأكد أن الملف APK سليم."))
            }
            if (archiveInfo.packageName != context.packageName) {
                partFile.delete()
                return@withContext Result.failure(
                    SecurityException("ملف التحديث لا يخص تطبيق Medoo (${archiveInfo.packageName}).")
                )
            }

            // Clean up older APKs before swapping in the new one
            updatesDir.listFiles()?.forEach { file ->
                if (file != partFile && file.name.endsWith(".apk")) {
                    file.delete()
                }
            }
            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            Result.success(targetFile)
        } catch (e: CancellationException) {
            partFile.delete()
            throw e
        } catch (e: Exception) {
            partFile.delete()
            Result.failure(Exception("فشل تنزيل التحديث: ${e.localizedMessage ?: "خطأ غير معروف"}", e))
        }
    }

    fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createUnknownSourcesIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun installApk(apkFile: File): Result<Unit> {
        return try {
            if (!apkFile.exists()) {
                return Result.failure(IllegalStateException("ملف التحديث غير موجود. يرجى إعادة التحميل."))
            }
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("تعذّر فتح مثبّت التحديث: ${e.localizedMessage ?: "خطأ"}", e))
        }
    }

    private fun hasZipHeader(file: File): Boolean {
        val header = ByteArray(4)
        FileInputStream(file).use { input ->
            if (input.read(header) != 4) return false
        }
        return header[0] == 0x50.toByte() &&
            header[1] == 0x4B.toByte() &&
            header[2] == 0x03.toByte() &&
            header[3] == 0x04.toByte()
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        fun compareVersions(remote: String, local: String): Int {
            fun parse(v: String): List<Int> = v.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore("-")
                .split(".")
                .map { part -> part.filter { it.isDigit() }.toIntOrNull() ?: 0 }

            val r = parse(remote)
            val l = parse(local)
            val maxLen = maxOf(r.size, l.size)
            for (i in 0 until maxLen) {
                val rv = r.getOrElse(i) { 0 }
                val lv = l.getOrElse(i) { 0 }
                if (rv != lv) return rv.compareTo(lv)
            }
            return 0
        }

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 MB"
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb >= 1.0) "%.1f MB".format(mb) else "${bytes / 1024} KB"
        }
    }
}
