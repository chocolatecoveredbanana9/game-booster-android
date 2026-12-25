package com.gamebooster.app.domain.usecase

import com.gamebooster.app.domain.model.ConnectionType
import com.gamebooster.app.domain.model.NetworkInfoSnapshot
import com.gamebooster.app.domain.model.SecurityCheckItem
import com.gamebooster.app.domain.model.SecurityLevel
import com.gamebooster.app.domain.model.SecurityReport

/**
 * Computes an honest, explainable security report solely from accessible Android network metadata.
 */
class CalculateSecurityReportUseCase {

    operator fun invoke(info: NetworkInfoSnapshot, nowMs: Long = System.currentTimeMillis()): SecurityReport {
        val checks = mutableListOf<SecurityCheckItem>()
        val recommendations = mutableListOf<String>()

        if (!info.isConnected) {
            return SecurityReport(
                timestampMs = nowMs,
                overallLevel = SecurityLevel.WARNING,
                summary = "No active network connection detected.",
                checks = listOf(
                    SecurityCheckItem(
                        title = "Connection Status",
                        value = "Offline",
                        level = SecurityLevel.WARNING,
                        explanation = "Connect to a Wi-Fi or cellular network to run a connection inspection."
                    )
                ),
                recommendations = listOf("Connect to a trusted Wi-Fi network using WPA2 or WPA3 encryption.")
            )
        }

        // 1. Network Transport Check
        val transportLevel = when (info.connectionType) {
            ConnectionType.WIFI -> SecurityLevel.SAFE
            ConnectionType.ETHERNET -> SecurityLevel.SAFE
            ConnectionType.CELLULAR -> SecurityLevel.SAFE
            else -> SecurityLevel.WARNING
        }
        checks += SecurityCheckItem(
            title = "Network Type",
            value = info.connectionType.label,
            level = transportLevel,
            explanation = when (info.connectionType) {
                ConnectionType.WIFI -> "Inspecting active Wi-Fi metadata where Android permits access."
                ConnectionType.CELLULAR -> "Cellular connections are encrypted between your device and carrier tower, though Wi-Fi protocol checks do not apply."
                else -> "Active transport type: ${info.connectionType.label}."
            }
        )

        // 2. Wi-Fi Encryption Protocol Check
        if (info.connectionType == ConnectionType.WIFI) {
            val proto = info.wifiDetails?.securityProtocol
            val (level, explanation) = when {
                proto == null -> {
                    recommendations += "Grant location permission if you want Android to expose full Wi-Fi SSID/security metadata (Android 10–14 restrictions)."
                    SecurityLevel.WARNING to "Android did not expose the Wi-Fi security protocol on this OS version or permission state."
                }
                proto.contains("OPEN", ignoreCase = true) || proto.equals("NONE", ignoreCase = true) -> {
                    recommendations += "Avoid logging into accounts or gaming purchases on open Wi-Fi. Enable a trusted VPN or switch to cellular."
                    SecurityLevel.HIGH_RISK to "This network appears unencrypted (OPEN). Traffic may be visible to nearby observers on the same network."
                }
                proto.contains("WEP", ignoreCase = true) -> {
                    recommendations += "Switch immediately to a WPA2-AES or WPA3 network. WEP encryption is obsolete and easily broken."
                    SecurityLevel.HIGH_RISK to "Legacy WEP encryption offers minimal protection against modern interception."
                }
                proto.contains("OWE", ignoreCase = true) -> {
                    SecurityLevel.SAFE to "Enhanced Open (OWE) encrypts wireless traffic on open networks."
                }
                proto.contains("WPA3", ignoreCase = true) || proto.contains("SAE", ignoreCase = true) -> {
                    SecurityLevel.SAFE to "WPA3 provides modern encryption and stronger protection against offline password guessing."
                }
                proto.contains("WPA2", ignoreCase = true) || proto.contains("PSK", ignoreCase = true) || proto.contains("EAP", ignoreCase = true) -> {
                    SecurityLevel.SAFE to "WPA2/Enterprise encryption is active. Ensure your router uses a strong passphrase and updated firmware."
                }
                proto.contains("WPA", ignoreCase = true) && !proto.contains("WPA2", ignoreCase = true) && !proto.contains("WPA3", ignoreCase = true) -> {
                    recommendations += "Upgrade router security from legacy WPA/TKIP to WPA2 (AES) or WPA3."
                    SecurityLevel.WARNING to "Legacy WPA encryption is weaker than WPA2/WPA3."
                }
                else -> {
                    SecurityLevel.WARNING to "Unrecognized security protocol label ($proto); verify router settings manually."
                }
            }

            checks += SecurityCheckItem(
                title = "Wi-Fi Security Protocol",
                value = proto ?: "UNAVAILABLE ON THIS DEVICE",
                level = level,
                explanation = explanation
            )

            val freq = info.wifiDetails?.frequencyMhz
            val band = info.wifiDetails?.bandLabel ?: "Unknown"
            checks += SecurityCheckItem(
                title = "Wi-Fi Band & Signal",
                value = if (freq != null) "$band ($freq MHz)" else band,
                level = if ((info.wifiDetails?.rssiDbm ?: -50) < -80) SecurityLevel.WARNING else SecurityLevel.SAFE,
                explanation = if ((info.wifiDetails?.rssiDbm ?: -50) < -80) {
                    "Very weak signal (${info.wifiDetails?.rssiDbm} dBm) can trigger disconnects and packet loss."
                } else {
                    "Current band is $band${info.wifiDetails?.rssiDbm?.let { " at $it dBm" } ?: ""}."
                }
            )
            if ((info.wifiDetails?.rssiDbm ?: -50) < -80) {
                recommendations += "Move closer to your Wi-Fi access point or switch to a less congested channel."
            }
        }

        // 3. Captive Portal / Validation Check
        when {
            info.isCaptivePortal -> {
                checks += SecurityCheckItem(
                    title = "Captive Portal / Internet Validation",
                    value = "Captive Portal Detected",
                    level = SecurityLevel.WARNING,
                    explanation = "This network requires a login portal or intercepts HTTP requests, typical on public hotspots."
                )
                recommendations += "Treat captive portal Wi-Fi as untrusted. Complete sign-in carefully and avoid sensitive logins."
            }
            !info.isValidated -> {
                checks += SecurityCheckItem(
                    title = "Internet Validation",
                    value = "Unvalidated",
                    level = SecurityLevel.WARNING,
                    explanation = "Android could not confirm full internet connectivity on this link."
                )
            }
            else -> {
                checks += SecurityCheckItem(
                    title = "Internet Validation",
                    value = "Validated",
                    level = SecurityLevel.SAFE,
                    explanation = "Android confirmed active internet reachability without a captive portal."
                )
            }
        }

        // 4. DNS Configuration Inspection
        val dnsText = if (info.dnsServers.isNotEmpty()) info.dnsServers.joinToString(", ") else "Unavailable"
        val hasPrivateDns = info.isPrivateDnsActive
        val dnsLevel: SecurityLevel
        val dnsExplanation: String
        val knownPublicDns = setOf("1.1.1.1", "1.0.0.1", "8.8.8.8", "8.8.4.4", "9.9.9.9", "149.112.112.112", "208.67.222.222", "208.67.220.220")
        val hasKnownPublic = info.dnsServers.any { it in knownPublicDns }
        val hasPrivateLanDns = info.dnsServers.any {
            it.startsWith("192.168.") || it.startsWith("10.") || it.startsWith("172.")
        }

        when {
            hasPrivateDns -> {
                dnsLevel = SecurityLevel.SAFE
                dnsExplanation = "Android Private DNS (DNS-over-TLS) is active${info.privateDnsServerName?.let { " ($it)" } ?: ""}, encrypting DNS lookups against eavesdropping."
            }
            info.dnsServers.isEmpty() -> {
                dnsLevel = SecurityLevel.WARNING
                dnsExplanation = "DNS server list was not exposed by the active network link properties."
            }
            hasKnownPublic -> {
                dnsLevel = SecurityLevel.SAFE
                dnsExplanation = "Using well-known public DNS resolver(s). Consider enabling Private DNS (DoT) in Android Settings for encrypted queries."
                recommendations += "Optionally enable Android Private DNS (e.g., dns.google or one.one.one.one) to encrypt DNS lookups."
            }
            hasPrivateLanDns -> {
                dnsLevel = SecurityLevel.SAFE
                dnsExplanation = "Using local router/gateway DNS. On public Wi-Fi, unencrypted router DNS can be spoofed; enable Private DNS or VPN when away from home."
                if (info.isMetered) {
                    recommendations += "Enable Private DNS in Android Settings when using unfamiliar or metered hotspots."
                }
            }
            else -> {
                dnsLevel = SecurityLevel.WARNING
                dnsExplanation = "Custom or ISP DNS servers detected ($dnsText). Verify you recognize them on untrusted networks."
                recommendations += "If you did not configure custom DNS, verify router DNS settings or switch to Private DNS."
            }
        }

        checks += SecurityCheckItem(
            title = "DNS Configuration",
            value = if (hasPrivateDns) "Private DNS Active • $dnsText" else dnsText,
            level = dnsLevel,
            explanation = dnsExplanation
        )

        // 5. VPN Tunnel Status
        checks += SecurityCheckItem(
            title = "VPN Protection",
            value = if (info.isVpnActive) "Active" else "Not Detected",
            level = SecurityLevel.SAFE,
            explanation = if (info.isVpnActive) {
                "An active VPN interface is encrypting outbound traffic across the network."
            } else {
                "No VPN is active. On private home Wi-Fi this is normal; on public Wi-Fi consider using a reputable VPN."
            }
        )

        // Overall status assignment
        val overallLevel = when {
            checks.any { it.level == SecurityLevel.HIGH_RISK } -> SecurityLevel.HIGH_RISK
            checks.any { it.level == SecurityLevel.WARNING } -> SecurityLevel.WARNING
            else -> SecurityLevel.SAFE
        }

        val summary = when (overallLevel) {
            SecurityLevel.SAFE -> "No high-risk configuration issues were detected in the metadata Android exposed."
            SecurityLevel.WARNING -> "One or more settings warrant review or Android limited visibility into Wi-Fi details."
            SecurityLevel.HIGH_RISK -> "Potentially insecure Wi-Fi configuration detected. Avoid sensitive activity on this network."
        }

        if (recommendations.isEmpty()) {
            recommendations += "Keep your router firmware and Android security updates current."
            recommendations += "Never share Wi-Fi admin passwords or disable WPA2/WPA3 protection."
        }

        return SecurityReport(
            timestampMs = nowMs,
            overallLevel = overallLevel,
            summary = summary,
            checks = checks,
            recommendations = recommendations.distinct()
        )
    }
}
