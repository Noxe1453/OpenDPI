package com.opendpi.app.vpn

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * Zero-overhead Wi-Fi SSID helper for optional Trusted Wi-Fi Auto-Pause rules.
 */
object WifiSsidHelper {

    fun normalizeSsid(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().removePrefix("\"").removeSuffix("\"").trim()
        if (cleaned.isEmpty() || cleaned.equals("<unknown ssid>", ignoreCase = true)) {
            return null
        }
        return cleaned
    }

    fun isTrusted(ssid: String?, trustedSsids: Set<String>): Boolean {
        val norm = normalizeSsid(ssid) ?: return false
        return trustedSsids.any { it.equals(norm, ignoreCase = true) }
    }

    fun hasLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun extractSsid(caps: NetworkCapabilities?): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val info = caps?.transportInfo as? WifiInfo
            val ssid = normalizeSsid(info?.ssid)
            if (ssid != null) return ssid
        }
        return null
    }

    @Suppress("DEPRECATION")
    fun getCurrentWifiSsid(context: Context): String? {
        if (!hasLocationPermission(context)) return null
        val cm = context.getSystemService(ConnectivityManager::class.java)
        if (cm != null) {
            val active = cm.activeNetwork
            if (active != null) {
                extractSsid(cm.getNetworkCapabilities(active))?.let { return it }
            }
            for (net in cm.allNetworks) {
                val caps = cm.getNetworkCapabilities(net) ?: continue
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                ) {
                    extractSsid(caps)?.let { return it }
                }
            }
        }
        val wm = context.applicationContext.getSystemService(WifiManager::class.java) ?: return null
        return runCatching { normalizeSsid(wm.connectionInfo?.ssid) }.getOrNull()
    }
}
