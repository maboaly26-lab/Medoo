package com.gradproject.routery.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    data object Dashboard : Screen("dashboard", "الرئيسية", Icons.Default.Dashboard)
    data object Devices : Screen("devices", "الأجهزة", Icons.Default.Devices)
    data object Wifi : Screen("wifi", "الواي فاي", Icons.Default.Wifi)
    data object Tools : Screen("tools", "الأدوات", Icons.Default.Build)

    companion object {
        val bottomItems = listOf(Dashboard, Devices, Wifi, Tools)
    }
}
