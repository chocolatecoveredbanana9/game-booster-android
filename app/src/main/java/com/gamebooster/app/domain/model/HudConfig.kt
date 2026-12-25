package com.gamebooster.app.domain.model

enum class HudPositionPreset(val label: String) {
    TOP_LEFT("Top Left"),
    TOP_RIGHT("Top Right"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_RIGHT("Bottom Right")
}

data class HudConfig(
    val enabled: Boolean = false,
    val compactMode: Boolean = true,
    val hiddenToPill: Boolean = false,
    val alpha: Float = 0.88f,
    val scale: Float = 1.0f,
    val positionX: Int = 24,
    val positionY: Int = 180,
    val showCpu: Boolean = true,
    val showGpu: Boolean = false,
    val showRam: Boolean = true,
    val showBattery: Boolean = true,
    val showTemperature: Boolean = true,
    val showPing: Boolean = true
)

enum class AppThemeStyle(val label: String, val description: String) {
    OLED_BLACK("OLED Pure Black", "#050505 canvas with sharp neon green borders"),
    CARBON_DARK("Carbon Dark", "#0B0B0B matte gaming chassis surface"),
    STEALTH_GREEN("Stealth Matrix", "Deep obsidian tint with subtle green ambient glow");

    companion object {
        fun fromName(name: String?): AppThemeStyle =
            entries.firstOrNull { it.name == name } ?: OLED_BLACK
    }
}

data class AppSettings(
    val activeMode: GamingMode = GamingMode.BALANCED,
    val defaultMode: GamingMode = GamingMode.BALANCED,
    val customRefreshRateMs: Long? = null, // null = follow active GamingMode
    val autoActivateHudOnGameLaunch: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val selectedTestServerId: String = "cloudflare",
    val autoSelectLowestLatencyServer: Boolean = true,
    val themeStyle: AppThemeStyle = AppThemeStyle.OLED_BLACK,
    val hudConfig: HudConfig = HudConfig()
) {
    val effectiveMonitorIntervalMs: Long
        get() = customRefreshRateMs ?: activeMode.monitorIntervalMs

    val effectiveHudIntervalMs: Long
        get() = activeMode.hudIntervalMs
}
