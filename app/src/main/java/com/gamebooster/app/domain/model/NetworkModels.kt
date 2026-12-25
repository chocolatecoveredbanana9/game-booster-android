package com.gamebooster.app.domain.model

enum class ConnectionType(val label: String) {
    WIFI("Wi-Fi"),
    CELLULAR("Cellular"),
    ETHERNET("Ethernet"),
    VPN("VPN"),
    NONE("Offline"),
    OTHER("Other")
}

enum class NetworkStability(val label: String) {
    EXCELLENT("EXCELLENT"),
    GOOD("GOOD"),
    FAIR("FAIR"),
    POOR("POOR"),
    OFFLINE("OFFLINE")
}

data class TestServer(
    val id: String,
    val name: String,
    val host: String,
    val port: Int = 443,
    val region: String,
    val description: String
)

data class ServerLatencyResult(
    val server: TestServer,
    val latencyMs: Long?,
    val jitterMs: Float?,
    val packetLossPercent: Float,
    val error: String? = null
)

data class WifiDetails(
    val ssid: String?,
    val bssidMasked: String?,
    val rssiDbm: Int?,
    val linkSpeedMbps: Int?,
    val frequencyMhz: Int?,
    val bandLabel: String,
    val securityProtocol: String?,
    val isLocationPermissionNeededForSsid: Boolean
)

data class NetworkInfoSnapshot(
    val isConnected: Boolean,
    val isValidated: Boolean,
    val isCaptivePortal: Boolean,
    val isMetered: Boolean,
    val isVpnActive: Boolean,
    val connectionType: ConnectionType,
    val estimatedDownKbps: Int?,
    val estimatedUpKbps: Int?,
    val dnsServers: List<String>,
    val isPrivateDnsActive: Boolean,
    val privateDnsServerName: String?,
    val wifiDetails: WifiDetails?
)

data class NetworkDiagnosticResult(
    val timestampMs: Long,
    val server: TestServer,
    val pingMs: Long?,
    val minPingMs: Long?,
    val maxPingMs: Long?,
    val jitterMs: Float?,
    val packetLossPercent: Float,
    val downloadMbps: Float?,
    val uploadMbps: Float?,
    val stability: NetworkStability,
    val errorMessage: String? = null
)
