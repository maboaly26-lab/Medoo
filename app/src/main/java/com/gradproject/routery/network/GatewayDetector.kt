package com.gradproject.routery.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.net.Inet4Address

object GatewayDetector {

    fun detectGatewayIp(context: Context): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return "192.168.1.1"
        val activeNetwork = cm.activeNetwork ?: return "192.168.1.1"
        val linkProps = cm.getLinkProperties(activeNetwork) ?: return "192.168.1.1"

        val gateway = linkProps.routes
            .firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }
            ?.gateway
            ?.hostAddress

        return gateway?.takeIf { it.isNotBlank() && it != "0.0.0.0" } ?: "192.168.1.1"
    }

    fun getLocalIpAddress(context: Context): String? {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return null
        val activeNetwork = cm.activeNetwork ?: return null
        val linkProps = cm.getLinkProperties(activeNetwork) ?: return null
        return linkProps.linkAddresses
            .map { it.address }
            .firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
            ?.hostAddress
    }

    fun isConnectedToWifi(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
}
