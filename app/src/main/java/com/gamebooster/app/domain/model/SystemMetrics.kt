package com.gamebooster.app.domain.model

/**
 * Honest wrapper for any device metric so the app never invents fake numbers.
 */
sealed class MetricValue<out T> {
    data class Available<T>(
        val value: T,
        val source: String = "Public Android API"
    ) : MetricValue<T>()

    data class Unavailable(
        val reason: String = "Restricted by Android public API policy",
        val label: String = "UNAVAILABLE ON THIS DEVICE"
    ) : MetricValue<Nothing>()

    val isAvailable: Boolean
        get() = this is Available

    fun getOrNull(): T? = (this as? Available)?.value
}

enum class ThermalState(val label: String) {
    NONE("NORMAL"),
    LIGHT("LIGHT"),
    MODERATE("MODERATE"),
    SEVERE("SEVERE"),
    CRITICAL("CRITICAL"),
    EMERGENCY("EMERGENCY"),
    SHUTDOWN("SHUTDOWN"),
    UNKNOWN("UNAVAILABLE")
}

data class BatterySnapshot(
    val percentage: MetricValue<Int>,
    val temperatureCelsius: MetricValue<Float>,
    val isCharging: Boolean,
    val chargingSource: String,
    val health: String,
    val voltageMv: MetricValue<Int>
)

data class MemorySnapshot(
    val usedBytes: Long,
    val availableBytes: Long,
    val totalBytes: Long,
    val usedPercent: Float,
    val isLowMemory: Boolean
)

data class CpuSnapshot(
    val usagePercent: MetricValue<Float>,
    val coreCount: Int,
    val currentClockMhz: MetricValue<Int>,
    val architecture: String
)

data class GpuSnapshot(
    val usagePercent: MetricValue<Float>
)

data class TemperatureSnapshot(
    val deviceCelsius: MetricValue<Float>,
    val thermalState: ThermalState,
    val thermalHeadroom: MetricValue<Float>
)

data class SystemMetrics(
    val timestampMs: Long,
    val battery: BatterySnapshot,
    val memory: MemorySnapshot,
    val cpu: CpuSnapshot,
    val gpu: GpuSnapshot,
    val temperature: TemperatureSnapshot,
    val networkType: String,
    val isConnected: Boolean,
    val latencyMs: MetricValue<Long>
)

data class TelemetryHistory(
    val ramUsagePercent: List<Float> = emptyList(),
    val batteryTempC: List<Float> = emptyList(),
    val cpuUsagePercent: List<Float> = emptyList(),
    val latencyMs: List<Float> = emptyList()
)
