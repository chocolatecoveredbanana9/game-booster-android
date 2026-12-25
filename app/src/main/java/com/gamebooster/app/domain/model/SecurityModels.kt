package com.gamebooster.app.domain.model

enum class SecurityLevel(val title: String) {
    SAFE("SAFE"),
    WARNING("WARNING"),
    HIGH_RISK("HIGH RISK")
}

data class SecurityCheckItem(
    val title: String,
    val value: String,
    val level: SecurityLevel,
    val explanation: String
)

data class SecurityReport(
    val timestampMs: Long,
    val overallLevel: SecurityLevel,
    val summary: String,
    val checks: List<SecurityCheckItem>,
    val recommendations: List<String>,
    val disclaimer: String = "This inspection evaluates only public Android network metadata (security protocol, DNS settings, captive portal/validation status, and VPN presence). It does not scan other devices, intercept traffic, or detect all malware, rogue hotspots, or attacks."
) {
    fun toShareableText(): String = buildString {
        appendLine("GAME BOOSTER — Wi-Fi Security Report")
        appendLine("Overall Status: ${overallLevel.title}")
        appendLine("Summary: $summary")
        appendLine()
        appendLine("Checks:")
        checks.forEach { item ->
            appendLine("- [${item.level.title}] ${item.title}: ${item.value}")
            appendLine("  ${item.explanation}")
        }
        appendLine()
        appendLine("Recommendations:")
        recommendations.forEach { rec ->
            appendLine("• $rec")
        }
        appendLine()
        appendLine("Note: $disclaimer")
    }
}
