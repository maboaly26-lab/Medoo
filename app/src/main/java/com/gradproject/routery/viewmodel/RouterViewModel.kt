package com.gradproject.routery.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gradproject.routery.BuildConfig
import com.gradproject.routery.drivers.RouterDriver
import com.gradproject.routery.drivers.RouterDriverFactory
import com.gradproject.routery.model.ConnectedDevice
import com.gradproject.routery.model.DslInfo
import com.gradproject.routery.model.OperationResult
import com.gradproject.routery.model.RouterSession
import com.gradproject.routery.model.RouterVendor
import com.gradproject.routery.model.SpeedTestResult
import com.gradproject.routery.model.WifiConfig
import com.gradproject.routery.network.GatewayDetector
import com.gradproject.routery.security.CredentialStore
import com.gradproject.routery.updater.UpdateCheckResult
import com.gradproject.routery.updater.UpdateManager
import com.gradproject.routery.updater.UpdatePreferences
import com.gradproject.routery.updater.UpdateUiState
import com.gradproject.routery.utils.NetworkDiagnostics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class MainUiState(
    val gatewayIp: String = "192.168.1.1",
    val username: String = "admin",
    val password: String = "",
    val selectedVendor: RouterVendor = RouterVendor.DEMO,
    val isLoading: Boolean = false,
    val isLoggedIn: Boolean = false,
    val session: RouterSession? = null,
    val dslInfo: DslInfo? = null,
    val devices: List<ConnectedDevice> = emptyList(),
    val wifiConfigs: List<WifiConfig> = emptyList(),
    val speedTestResult: SpeedTestResult? = null,
    val pingResultText: String = "",
    val isOnWifi: Boolean = true,
    val errorText: String? = null
)

class RouterViewModel(application: Application) : AndroidViewModel(application) {

    private val credentialStore = CredentialStore(application)
    private val updatePrefs = UpdatePreferences(application)
    private val updateManager = UpdateManager(application)
    private var downloadJob: Job? = null
    private var driver: RouterDriver = RouterDriverFactory.create(RouterVendor.DEMO)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _updateState = MutableStateFlow(
        UpdateUiState(
            currentVersionName = BuildConfig.VERSION_NAME,
            currentVersionCode = BuildConfig.VERSION_CODE,
            updateUrl = updatePrefs.getUpdateUrl(),
            autoCheckEnabled = updatePrefs.isAutoCheckEnabled(),
            lastCheckedAt = updatePrefs.getLastCheckedAt()
        )
    )
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>()
    val snackbarMessage = _snackbarMessage.asSharedFlow()

    init {
        val detectedGateway = GatewayDetector.detectGatewayIp(application)
        val savedGateway = credentialStore.getGateway() ?: detectedGateway
        val onWifi = GatewayDetector.isConnectedToWifi(application)

        _uiState.update {
            it.copy(
                gatewayIp = savedGateway,
                username = credentialStore.getUsername(),
                password = credentialStore.getPassword(),
                isOnWifi = onWifi
            )
        }

        if (_updateState.value.autoCheckEnabled && _updateState.value.updateUrl.isNotBlank()) {
            checkForUpdates(silent = true)
        }
    }

    fun updateGateway(value: String) = _uiState.update { it.copy(gatewayIp = value, errorText = null) }
    fun updateUsername(value: String) = _uiState.update { it.copy(username = value, errorText = null) }
    fun updatePassword(value: String) = _uiState.update { it.copy(password = value, errorText = null) }
    fun updateVendor(vendor: RouterVendor) = _uiState.update { it.copy(selectedVendor = vendor, errorText = null) }

    fun saveUpdateUrl(rawUrl: String) {
        val cleaned = rawUrl.trim()
        updatePrefs.setUpdateUrl(cleaned)
        _updateState.update {
            it.copy(
                updateUrl = cleaned,
                errorMessage = null,
                statusMessage = if (cleaned.isEmpty()) "تم مسح رابط التحديث." else "تم حفظ رابط التحديث."
            )
        }
        emitMessageAsync(if (cleaned.isEmpty()) "تم مسح رابط التحديث" else "تم حفظ رابط التحديث بنجاح")
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        updatePrefs.setAutoCheckEnabled(enabled)
        _updateState.update { it.copy(autoCheckEnabled = enabled) }
    }

    fun checkForUpdates(silent: Boolean = false, overrideUrl: String? = null) {
        if (_updateState.value.isChecking || _updateState.value.isDownloading) return

        val urlToUse = (overrideUrl ?: _updateState.value.updateUrl).trim()
        if (overrideUrl != null) {
            updatePrefs.setUpdateUrl(urlToUse)
            _updateState.update { it.copy(updateUrl = urlToUse) }
        }

        if (urlToUse.isEmpty()) {
            if (!silent) {
                val msg = "أضف رابط التحديث أولًا (ملف update.json أو رابط مستودع GitHub)."
                _updateState.update { it.copy(errorMessage = msg, statusMessage = null) }
                emitMessageAsync(msg)
            }
            return
        }

        viewModelScope.launch {
            _updateState.update {
                it.copy(
                    isChecking = true,
                    errorMessage = null,
                    statusMessage = if (silent) it.statusMessage else "جاري البحث عن تحديثات..."
                )
            }

            val result = updateManager.checkForUpdates(
                rawUrl = urlToUse,
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME
            )
            val now = System.currentTimeMillis()
            updatePrefs.setLastCheckedAt(now)

            when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            availableUpdate = result.manifest,
                            downloadedApkPath = null,
                            needsInstallPermission = false,
                            showUpdateDialog = true,
                            lastCheckedAt = now,
                            errorMessage = null,
                            statusMessage = "تحديث جديد متاح: v${result.manifest.versionName}"
                        )
                    }
                    if (!silent) {
                        emitMessage("تحديث جديد متاح: v${result.manifest.versionName}")
                    }
                }

                is UpdateCheckResult.UpToDate -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            availableUpdate = null,
                            downloadedApkPath = null,
                            needsInstallPermission = false,
                            showUpdateDialog = false,
                            lastCheckedAt = now,
                            errorMessage = null,
                            statusMessage = "لديك أحدث إصدار (v${it.currentVersionName})"
                        )
                    }
                    if (!silent) {
                        emitMessage("التطبيق محدّث لأحدث إصدار (v${BuildConfig.VERSION_NAME})")
                    }
                }

                is UpdateCheckResult.Error -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            lastCheckedAt = now,
                            errorMessage = if (silent) null else result.message,
                            statusMessage = if (silent) it.statusMessage else null
                        )
                    }
                    if (!silent) {
                        emitMessage(result.message)
                    }
                }
            }
        }
    }

    fun startUpdateDownload() {
        val manifest = _updateState.value.availableUpdate ?: return
        if (_updateState.value.isDownloading) return

        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _updateState.update {
                it.copy(
                    isDownloading = true,
                    downloadProgress = -1f,
                    downloadedBytes = 0L,
                    totalBytes = manifest.fileSizeBytes ?: 0L,
                    downloadedApkPath = null,
                    needsInstallPermission = false,
                    errorMessage = null,
                    statusMessage = "جاري تنزيل التحديث v${manifest.versionName}..."
                )
            }

            try {
                val result = updateManager.downloadApk(manifest) { downloaded, total ->
                    val progress = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else -1f
                    _updateState.update {
                        it.copy(
                            downloadedBytes = downloaded,
                            totalBytes = if (total > 0L) total else it.totalBytes,
                            downloadProgress = progress
                        )
                    }
                }

                result.onSuccess { file ->
                    _updateState.update {
                        it.copy(
                            isDownloading = false,
                            downloadProgress = 1f,
                            downloadedApkPath = file.absolutePath,
                            statusMessage = "تم تنزيل التحديث وجاهز للتثبيت."
                        )
                    }
                    installDownloadedUpdate()
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "فشل تنزيل التحديث"
                    _updateState.update {
                        it.copy(
                            isDownloading = false,
                            downloadProgress = 0f,
                            errorMessage = msg,
                            statusMessage = null
                        )
                    }
                    emitMessage(msg)
                }
            } catch (_: CancellationException) {
                _updateState.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 0f,
                        statusMessage = "تم إلغاء التنزيل."
                    )
                }
            }
        }
    }

    fun cancelUpdateDownload() {
        downloadJob?.cancel()
        downloadJob = null
    }

    fun installDownloadedUpdate() {
        val path = _updateState.value.downloadedApkPath ?: return
        val file = File(path)
        if (!file.exists()) {
            _updateState.update {
                it.copy(
                    downloadedApkPath = null,
                    errorMessage = "ملف التحديث غير موجود. اضغط تنزيل وتحديث مرة أخرى."
                )
            }
            return
        }

        if (!updateManager.canInstallPackages()) {
            _updateState.update {
                it.copy(
                    needsInstallPermission = true,
                    statusMessage = "بانتظار إذن تثبيت التطبيقات من هذا المصدر..."
                )
            }
            emitMessageAsync("يرجى السماح لتطبيق Medoo بتثبيت التحديثات")
            return
        }

        _updateState.update { it.copy(needsInstallPermission = false, errorMessage = null) }
        updateManager.installApk(file).onFailure { err ->
            val msg = err.localizedMessage ?: "تعذّر فتح مثبّت التحديث"
            _updateState.update { it.copy(errorMessage = msg) }
            emitMessageAsync(msg)
        }
    }

    fun openUnknownSourcesSettings() {
        try {
            getApplication<Application>().startActivity(updateManager.createUnknownSourcesIntent())
        } catch (_: Exception) {
            emitMessageAsync("تعذّر فتح إعدادات السماح بالتثبيت تلقائيًا.")
        }
    }

    fun onAppResumed() {
        val state = _updateState.value
        if (state.needsInstallPermission && !state.downloadedApkPath.isNullOrBlank() && updateManager.canInstallPackages()) {
            installDownloadedUpdate()
        }
    }

    fun showUpdateDialog() {
        if (_updateState.value.availableUpdate != null) {
            _updateState.update { it.copy(showUpdateDialog = true) }
        }
    }

    fun dismissUpdateDialog() {
        if (_updateState.value.availableUpdate?.mandatory == true) return
        _updateState.update { it.copy(showUpdateDialog = false) }
    }

    fun login(useDemoMode: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorText = null) }
            val state = _uiState.value

            val targetVendor = when {
                useDemoMode || state.selectedVendor == RouterVendor.DEMO -> RouterVendor.DEMO
                state.selectedVendor == RouterVendor.AUTO -> RouterDriverFactory.autoDetectVendor(state.gatewayIp)
                else -> state.selectedVendor
            }

            driver = RouterDriverFactory.create(targetVendor)
            val result = driver.login(state.gatewayIp, state.username, state.password)

            when (result) {
                is OperationResult.Success -> {
                    val isDemo = targetVendor == RouterVendor.DEMO
                    if (!isDemo) {
                        credentialStore.saveLogin(state.gatewayIp, state.username, state.password, targetVendor)
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isLoggedIn = true,
                            session = RouterSession(state.gatewayIp, state.username, targetVendor, isDemo)
                        )
                    }
                    emitMessage(result.message ?: "تم تسجيل الدخول بنجاح")
                    refreshAll()
                }
                is OperationResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorText = result.message) }
                }
            }
        }
    }

    fun logout() {
        _uiState.update {
            it.copy(
                isLoggedIn = false,
                session = null,
                dslInfo = null,
                devices = emptyList(),
                wifiConfigs = emptyList(),
                errorText = null
            )
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val localIp = GatewayDetector.getLocalIpAddress(getApplication())

            val dslRes = driver.getDslInfo()
            val devRes = driver.getConnectedDevices(localIp)
            val wifiRes = driver.getWifiConfigs()

            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    dslInfo = (dslRes as? OperationResult.Success)?.data ?: current.dslInfo,
                    devices = (devRes as? OperationResult.Success)?.data?.map { dev ->
                        val savedAlias = credentialStore.getDeviceAlias(dev.mac)
                        if (!savedAlias.isNullOrBlank()) dev.copy(alias = savedAlias) else dev
                    } ?: current.devices,
                    wifiConfigs = (wifiRes as? OperationResult.Success)?.data ?: current.wifiConfigs
                )
            }
        }
    }

    fun toggleDeviceBlock(device: ConnectedDevice) {
        if (device.isCurrentDevice && !device.isBlocked) {
            emitMessageAsync("تحذير أمان: لا يمكنك حظر الجهاز الذي تستخدمه حاليًا!")
            return
        }
        viewModelScope.launch {
            val res = driver.setDeviceBlocked(device.mac, !device.isBlocked)
            when (res) {
                is OperationResult.Success -> {
                    emitMessage(res.message ?: "تم تحديث حالة الجهاز")
                    refreshDevicesOnly()
                }
                is OperationResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun renameDevice(mac: String, newAlias: String) {
        credentialStore.saveDeviceAlias(mac, newAlias)
        _uiState.update { state ->
            state.copy(
                devices = state.devices.map {
                    if (it.mac.equals(mac, ignoreCase = true)) it.copy(alias = newAlias.trim()) else it
                }
            )
        }
        emitMessageAsync("تم حفظ الاسم المخصص للجهاز")
    }

    private suspend fun refreshDevicesOnly() {
        val localIp = GatewayDetector.getLocalIpAddress(getApplication())
        val devRes = driver.getConnectedDevices(localIp)
        if (devRes is OperationResult.Success) {
            _uiState.update { state ->
                state.copy(
                    devices = devRes.data.map { dev ->
                        val alias = credentialStore.getDeviceAlias(dev.mac)
                        if (!alias.isNullOrBlank()) dev.copy(alias = alias) else dev
                    }
                )
            }
        }
    }

    fun saveWifiConfig(config: WifiConfig) {
        if (config.ssid.length < 3) {
            emitMessageAsync("اسم الشبكة يجب أن يكون 3 أحرف على الأقل")
            return
        }
        if (config.password.length < 8) {
            emitMessageAsync("كلمة المرور يجب أن تكون 8 خانات على الأقل")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val res = driver.updateWifiConfig(config)
            _uiState.update { it.copy(isLoading = false) }
            when (res) {
                is OperationResult.Success -> {
                    emitMessage(res.message ?: "تم حفظ إعدادات الواي فاي")
                    refreshAll()
                }
                is OperationResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun applyDns(primary: String, secondary: String) {
        if (!NetworkDiagnostics.isValidIpv4(primary) || !NetworkDiagnostics.isValidIpv4(secondary)) {
            emitMessageAsync("عنوان DNS غير صحيح. مثال: 1.1.1.1")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val res = driver.setDns(primary.trim(), secondary.trim())
            _uiState.update { it.copy(isLoading = false) }
            when (res) {
                is OperationResult.Success -> {
                    emitMessage(res.message ?: "تم تطبيق DNS بنجاح")
                    refreshAll()
                }
                is OperationResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun rebootRouter() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val res = driver.reboot()
            _uiState.update { it.copy(isLoading = false) }
            when (res) {
                is OperationResult.Success -> {
                    emitMessage(res.message ?: "جاري إعادة تشغيل الراوتر...")
                    refreshAll()
                }
                is OperationResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun runPing(host: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(pingResultText = "جاري الفحص...") }
            val isDemo = _uiState.value.session?.isDemoMode == true
            val result = if (isDemo) {
                "متوسط الاستجابة إلى $host: 22 ms (ثابت - وضع تجريبي)"
            } else {
                val ms = NetworkDiagnostics.tcpPing(host.trim(), 53)
                if (ms != null) "متوسط الاستجابة إلى $host: $ms ms"
                else "فشل الوصول إلى $host"
            }
            _uiState.update { it.copy(pingResultText = result) }
        }
    }

    fun runSpeedCheck() {
        viewModelScope.launch {
            val isDemo = _uiState.value.session?.isDemoMode == true
            val res = NetworkDiagnostics.runQuickCheck(isDemo)
            _uiState.update { it.copy(speedTestResult = res) }
        }
    }

    private suspend fun emitMessage(msg: String) = _snackbarMessage.emit(msg)
    private fun emitMessageAsync(msg: String) {
        viewModelScope.launch { _snackbarMessage.emit(msg) }
    }
}
