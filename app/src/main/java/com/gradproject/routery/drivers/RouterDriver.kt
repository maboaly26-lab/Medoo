package com.gradproject.routery.drivers

import com.gradproject.routery.model.ConnectedDevice
import com.gradproject.routery.model.DslInfo
import com.gradproject.routery.model.OperationResult
import com.gradproject.routery.model.RouterVendor
import com.gradproject.routery.model.WifiConfig

interface RouterDriver {
    val vendor: RouterVendor
    suspend fun login(gatewayIp: String, username: String, password: String): OperationResult<Boolean>
    suspend fun getDslInfo(): OperationResult<DslInfo>
    suspend fun getConnectedDevices(localIp: String?): OperationResult<List<ConnectedDevice>>
    suspend fun setDeviceBlocked(mac: String, blocked: Boolean): OperationResult<Boolean>
    suspend fun getWifiConfigs(): OperationResult<List<WifiConfig>>
    suspend fun updateWifiConfig(config: WifiConfig): OperationResult<Boolean>
    suspend fun setDns(primary: String, secondary: String): OperationResult<Boolean>
    suspend fun reboot(): OperationResult<Boolean>
}
