package com.gamebooster.app

import com.gamebooster.app.domain.model.ConnectionType
import com.gamebooster.app.domain.model.NetworkInfoSnapshot
import com.gamebooster.app.domain.model.SecurityLevel
import com.gamebooster.app.domain.model.WifiDetails
import com.gamebooster.app.domain.usecase.CalculateSecurityReportUseCase
import org.junit.Assert.assertEquals
import org.junit.Test

class SecurityReportUseCaseTest {
    private val useCase = CalculateSecurityReportUseCase()

    @Test
    fun openWifi_isHighRisk() {
        val report = useCase(
            NetworkInfoSnapshot(
                isConnected = true,
                isValidated = true,
                isCaptivePortal = false,
                isMetered = false,
                isVpnActive = false,
                connectionType = ConnectionType.WIFI,
                estimatedDownKbps = 50000,
                estimatedUpKbps = 10000,
                dnsServers = listOf("1.1.1.1"),
                isPrivateDnsActive = true,
                privateDnsServerName = "one.one.one.one",
                wifiDetails = WifiDetails("FreeCoffee", null, -55, 144, 2412, "2.4 GHz", "OPEN", false)
            )
        )
        assertEquals(SecurityLevel.HIGH_RISK, report.overallLevel)
    }

    @Test
    fun wpa3WithPrivateDns_isSafe() {
        val report = useCase(
            NetworkInfoSnapshot(
                isConnected = true,
                isValidated = true,
                isCaptivePortal = false,
                isMetered = false,
                isVpnActive = false,
                connectionType = ConnectionType.WIFI,
                estimatedDownKbps = 250000,
                estimatedUpKbps = 100000,
                dnsServers = listOf("1.1.1.1"),
                isPrivateDnsActive = true,
                privateDnsServerName = "one.one.one.one",
                wifiDetails = WifiDetails("Home5G", null, -48, 866, 5180, "5 GHz", "WPA3-SAE", false)
            )
        )
        assertEquals(SecurityLevel.SAFE, report.overallLevel)
    }

    @Test
    fun captivePortal_isWarning() {
        val report = useCase(
            NetworkInfoSnapshot(
                isConnected = true,
                isValidated = false,
                isCaptivePortal = true,
                isMetered = true,
                isVpnActive = false,
                connectionType = ConnectionType.WIFI,
                estimatedDownKbps = 20000,
                estimatedUpKbps = 5000,
                dnsServers = listOf("192.168.1.1"),
                isPrivateDnsActive = false,
                privateDnsServerName = null,
                wifiDetails = WifiDetails("HotelWifi", null, -60, 72, 5180, "5 GHz", "WPA/WPA2-PSK", false)
            )
        )
        assertEquals(SecurityLevel.WARNING, report.overallLevel)
    }
}
