package com.gamebooster.app.monitoring.network

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.gamebooster.app.domain.model.ConnectionType
import com.gamebooster.app.domain.model.NetworkInfoSnapshot
import com.gamebooster.app.domain.model.WifiDetails

/**
 * Inspects current active network metadata using ConnectivityManager and WifiManager.
 * Performs NO unauthorized network scanning and respects Android 10+ SSID/security privacy rules.
 */
class NetworkMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    fun readInfo(): NetworkInfoSnapshot {
        val activeNetwork = connectivityManager.activeNetwork
        val caps = activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        val linkProps = activeNetwork?.let { connectivityManager.getLinkProperties(it) }

        if (activeNetwork == null || caps == null) {
            return NetworkInfoSnapshot(
                isConnected = false,
                isValidated = false,
                isCaptivePortal = false,
                isMetered = false,
                isVpnActive = false,
                connectionType = ConnectionType.NONE,
                estimatedDownKbps = null,
                estimatedUpKbps = null,
                dnsServers = emptyList(),
                isPrivateDnsActive = false,
                privateDnsServerName = null,
                wifiDetails = null
            )
        }

        val isVpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        val type = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ConnectionType.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> ConnectionType.ETHERNET
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ConnectionType.CELLULAR
            isVpn -> ConnectionType.VPN
            else -> ConnectionType.OTHER
        }

        val isConnected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val isCaptivePortal = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)
        val isMetered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)

        val downKbps = caps.linkDownstreamBandwidthKbps.takeIf { it > 0 }
        val upKbps = caps.linkUpstreamBandwidthKbps.takeIf { it > 0 }

        val dnsServers = linkProps?.dnsServers?.mapNotNull { it.hostAddress }.orEmpty()
        val isPrivateDns = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            linkProps?.isPrivateDnsActive == true
        } else {
            false
        }
        val privateDnsName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            linkProps?.privateDnsServerName
        } else {
            null
        }

        val wifiDetails = if (type == ConnectionType.WIFI) {
            readWifiDetails(caps)
        } else {
            null
        }

        return NetworkInfoSnapshot(
            isConnected = isConnected,
            isValidated = isValidated,
            isCaptivePortal = isCaptivePortal,
            isMetered = isMetered,
            isVpnActive = isVpn,
            connectionType = type,
            estimatedDownKbps = downKbps,
            estimatedUpKbps = upKbps,
            dnsServers = dnsServers,
            isPrivateDnsActive = isPrivateDns,
            privateDnsServerName = privateDnsName,
            wifiDetails = wifiDetails
        )
    }

    @Suppress("DEPRECATION")
    private fun readWifiDetails(caps: NetworkCapabilities): WifiDetails {
        val hasFineLoc = ContextCompat.checkSelfPermission(
            appContext, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val wifiInfo: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (caps.transportInfo as? WifiInfo) ?: try {
                wifiManager.connectionInfo
            } catch (_: SecurityException) {
                null
            }
        } else {
            try {
                wifiManager.connectionInfo
            } catch (_: SecurityException) {
                null
            }
        }

        val rawSsid = wifiInfo?.ssid?.trim('"')
        val cleanSsid = when {
            rawSsid.isNullOrBlank() || rawSsid == "<unknown ssid>" || rawSsid == "0x" -> null
            else -> rawSsid
        }

        val rawBssid = wifiInfo?.bssid
        val maskedBssid = if (!rawBssid.isNullOrBlank() && rawBssid != "02:00:00:00:00:00") {
            val parts = rawBssid.split(":")
            if (parts.size == 6) "${parts[0]}:${parts[1]}:${parts[2]}:XX:XX:${parts[5]}" else rawBssid
        } else {
            null
        }

        val rssi = wifiInfo?.rssi?.takeIf { it in -126..0 }
        val linkSpeed = wifiInfo?.linkSpeed?.takeIf { it > 0 }
        val freq = wifiInfo?.frequency?.takeIf { it > 0 }
        val band = when {
            freq == null -> "Unknown"
            freq in 2400..2500 -> "2.4 GHz"
            freq in 4900..5900 -> "5 GHz"
            freq in 5925..7125 -> "6 GHz"
            else -> "$freq MHz"
        }

        val securityProtocol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && wifiInfo != null) {
            when (wifiInfo.currentSecurityType) {
                WifiInfo.SECURITY_TYPE_OPEN -> "OPEN"
                WifiInfo.SECURITY_TYPE_WEP -> "WEP"
                WifiInfo.SECURITY_TYPE_PSK -> "WPA/WPA2-PSK"
                WifiInfo.SECURITY_TYPE_EAP -> "WPA2-Enterprise (EAP)"
                WifiInfo.SECURITY_TYPE_SAE -> "WPA3-SAE"
                WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE_192_BIT -> "WPA3-Enterprise 192-bit"
                WifiInfo.SECURITY_TYPE_OWE -> "Enhanced Open (OWE)"
                WifiInfo.SECURITY_TYPE_WAPI_PSK -> "WAPI-PSK"
                WifiInfo.SECURITY_TYPE_WAPI_CERT -> "WAPI-CERT"
                WifiInfo.SECURITY_TYPE_EAP_WPA3_ENTERPRISE -> "WPA3-Enterprise"
                else -> null
            }
        } else {
            null
        }

        return WifiDetails(
            ssid = cleanSsid,
            bssidMasked = maskedBssid,
            rssiDbm = rssi,
            linkSpeedMbps = linkSpeed,
            frequencyMhz = freq,
            bandLabel = band,
            securityProtocol = securityProtocol,
            isLocationPermissionNeededForSsid = cleanSsid == null && !hasFineLoc
        )
    }
}
