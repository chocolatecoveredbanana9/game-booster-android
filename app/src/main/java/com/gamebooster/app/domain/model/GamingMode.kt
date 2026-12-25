package com.gamebooster.app.domain.model

/**
 * Supported monitoring & HUD profiles.
 * Note: These modes honestly tune monitoring intervals, HUD refresh rates,
 * and recommendations. They do NOT overclock CPU/GPU or alter protected OS settings.
 */
enum class GamingMode(
    val displayName: String,
    val shortLabel: String,
    val description: String,
    val monitorIntervalMs: Long,
    val hudIntervalMs: Long,
    val pingIntervalMs: Long,
    val recommendations: List<String>
) {
    LOW_POWER(
        displayName = "LOW POWER MODE",
        shortLabel = "LOW POWER",
        description = "Minimizes polling and background overhead to preserve battery life during casual sessions.",
        monitorIntervalMs = 5_000L,
        hudIntervalMs = 5_000L,
        pingIntervalMs = 15_000L,
        recommendations = listOf(
            "Reduced telemetry sampling interval (5s) saves wakeups.",
            "Lower screen brightness and disable 5G if signal is weak.",
            "Keep Floating HUD in compact mode or pause it when idle.",
            "Avoid charging heavily while gaming to limit battery heat."
        )
    ),
    BALANCED(
        displayName = "BALANCED MODE",
        shortLabel = "BALANCED",
        description = "Standard refresh intervals providing responsive telemetry without unnecessary battery drain.",
        monitorIntervalMs = 2_000L,
        hudIntervalMs = 2_500L,
        pingIntervalMs = 8_000L,
        recommendations = listOf(
            "Balanced telemetry sampling (2s) with steady HUD updates.",
            "Close unused media streaming apps from the Recent Apps switcher.",
            "Stay connected to a stable 5 GHz Wi-Fi band when available.",
            "Monitor battery temperature; keep it below 40°C for comfort."
        )
    ),
    PERFORMANCE(
        displayName = "PERFORMANCE MODE",
        shortLabel = "PERFORMANCE",
        description = "High-frequency live telemetry, expanded HUD readiness, and low-latency diagnostics.",
        monitorIntervalMs = 1_000L,
        hudIntervalMs = 1_000L,
        pingIntervalMs = 4_000L,
        recommendations = listOf(
            "Close background apps manually via Recents to free available RAM.",
            "Enable Do Not Disturb to prevent pop-up interruptions.",
            "Enable the Floating HUD overlay to monitor thermal status live.",
            "Play in a cool, well-ventilated area to minimize thermal throttling."
        )
    );

    companion object {
        fun fromName(name: String?): GamingMode {
            return entries.firstOrNull { it.name == name } ?: BALANCED
        }
    }
}
