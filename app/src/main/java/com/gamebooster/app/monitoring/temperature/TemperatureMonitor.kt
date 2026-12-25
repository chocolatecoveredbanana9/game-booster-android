package com.gamebooster.app.monitoring.temperature

import android.content.Context
import android.os.Build
import android.os.PowerManager
import com.gamebooster.app.domain.model.MetricValue
import com.gamebooster.app.domain.model.TemperatureSnapshot
import com.gamebooster.app.domain.model.ThermalState
import java.io.File

/**
 * Reads device thermal state via PowerManager (Android 10+ public API),
 * optional thermal headroom (Android 11+), and safe read-only thermal zones
 * if exposed by the device kernel. Never fabricates temperatures.
 */
class TemperatureMonitor(context: Context) {
    private val powerManager =
        context.applicationContext.getSystemService(Context.POWER_SERVICE) as PowerManager

    private var sysfsChecked = false
    private var readableThermalFile: File? = null

    fun read(): TemperatureSnapshot {
        val state = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            when (powerManager.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> ThermalState.NONE
                PowerManager.THERMAL_STATUS_LIGHT -> ThermalState.LIGHT
                PowerManager.THERMAL_STATUS_MODERATE -> ThermalState.MODERATE
                PowerManager.THERMAL_STATUS_SEVERE -> ThermalState.SEVERE
                PowerManager.THERMAL_STATUS_CRITICAL -> ThermalState.CRITICAL
                PowerManager.THERMAL_STATUS_EMERGENCY -> ThermalState.EMERGENCY
                PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalState.SHUTDOWN
                else -> ThermalState.UNKNOWN
            }
        } else {
            ThermalState.UNKNOWN
        }

        val headroom = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val value = powerManager.getThermalHeadroom(0)
                if (!value.isNaN() && value >= 0f && value <= 10f) {
                    MetricValue.Available(value, "PowerManager")
                } else {
                    MetricValue.Unavailable("Thermal headroom unsupported")
                }
            } catch (_: Exception) {
                MetricValue.Unavailable("Thermal headroom unsupported")
            }
        } else {
            MetricValue.Unavailable("Requires Android 11+")
        }

        val deviceC = readDeviceTempCelsius()

        return TemperatureSnapshot(
            deviceCelsius = deviceC,
            thermalState = state,
            thermalHeadroom = headroom
        )
    }

    private fun readDeviceTempCelsius(): MetricValue<Float> {
        if (!sysfsChecked) {
            sysfsChecked = true
            readableThermalFile = findReadableThermalZone()
        }
        val file = readableThermalFile ?: return MetricValue.Unavailable(
            reason = "Numeric SoC/skin °C blocked by Android SELinux (use battery temp & thermal state)"
        )
        return try {
            val raw = file.readText().trim().toFloatOrNull() ?: return MetricValue.Unavailable("Invalid thermal value")
            val normalized = if (raw > 1000f) raw / 1000f else if (raw > 150f) raw / 10f else raw
            if (normalized in 5f..120f) {
                MetricValue.Available(normalized, file.parentFile?.name ?: "thermal_zone")
            } else {
                MetricValue.Unavailable("Thermal zone out of expected range")
            }
        } catch (_: Exception) {
            readableThermalFile = null
            MetricValue.Unavailable("Thermal zone access denied")
        }
    }

    private fun findReadableThermalZone(): File? {
        return try {
            val dir = File("/sys/class/thermal")
            if (!dir.exists() || !dir.canRead()) return null
            val zones = dir.listFiles { f -> f.isDirectory && f.name.startsWith("thermal_zone") }
                ?.sortedBy { it.name } ?: return null
            zones.firstOrNull { zone ->
                val temp = File(zone, "temp")
                try {
                    if (!temp.exists() || !temp.canRead()) return@firstOrNull false
                    val v = temp.readText().trim().toFloatOrNull() ?: return@firstOrNull false
                    val c = if (v > 1000f) v / 1000f else if (v > 150f) v / 10f else v
                    c in 5f..120f
                } catch (_: Exception) {
                    false
                }
            }?.let { File(it, "temp") }
        } catch (_: Exception) {
            null
        }
    }
}
