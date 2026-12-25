package com.gamebooster.app.monitoring.cpu

import android.os.Build
import com.gamebooster.app.domain.model.CpuSnapshot
import com.gamebooster.app.domain.model.MetricValue
import java.io.File

/**
 * Reads CPU utilization only if /proc/stat is permitted by SELinux on the device.
 * On Android 8+ (API 26+), SELinux typically blocks third-party apps from reading /proc/stat.
 * In that case this monitor honestly returns UNAVAILABLE ON THIS DEVICE.
 */
class CpuMonitor {
    private var prevTotal: Long = -1L
    private var prevIdle: Long = -1L
    private var procStatDenied: Boolean = false

    fun read(): CpuSnapshot {
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val arch = Build.SUPPORTED_ABIS.firstOrNull() ?: "Unknown"
        val usage = readCpuUsagePercent()
        val clockMhz = readAverageClockMhz(cores)
        return CpuSnapshot(
            usagePercent = usage,
            coreCount = cores,
            currentClockMhz = clockMhz,
            architecture = arch
        )
    }

    private fun readCpuUsagePercent(): MetricValue<Float> {
        if (procStatDenied) {
            return MetricValue.Unavailable(
                reason = "Blocked by Android 8+ SELinux (/proc/stat restricted)"
            )
        }
        return try {
            val file = File("/proc/stat")
            if (!file.exists() || !file.canRead()) {
                procStatDenied = true
                return MetricValue.Unavailable(
                    reason = "Blocked by Android SELinux (/proc/stat not readable)"
                )
            }
            val firstLine = file.useLines { lines -> lines.firstOrNull { it.startsWith("cpu ") } }
                ?: return MetricValue.Unavailable(reason = "No aggregate CPU row in /proc/stat")
            val parts = firstLine.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
            if (parts.size < 4) {
                return MetricValue.Unavailable(reason = "Unexpected /proc/stat format")
            }
            val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
            val total = parts.sum()

            if (prevTotal < 0L) {
                prevTotal = total
                prevIdle = idle
                return MetricValue.Unavailable(
                    reason = "Calibrating delta sample...",
                    label = "MEASURING..."
                )
            }

            val deltaTotal = total - prevTotal
            val deltaIdle = idle - prevIdle
            prevTotal = total
            prevIdle = idle

            if (deltaTotal <= 0L) {
                return MetricValue.Unavailable(reason = "Waiting for next CPU tick")
            }
            val usage = (((deltaTotal - deltaIdle).toFloat() / deltaTotal.toFloat()) * 100f)
                .coerceIn(0f, 100f)
            MetricValue.Available(usage, source = "/proc/stat")
        } catch (_: SecurityException) {
            procStatDenied = true
            MetricValue.Unavailable(reason = "Blocked by Android SELinux policy")
        } catch (_: Exception) {
            procStatDenied = true
            MetricValue.Unavailable(reason = "CPU utilization not exposed by kernel")
        }
    }

    private fun readAverageClockMhz(coreCount: Int): MetricValue<Int> {
        return try {
            val freqsKhz = mutableListOf<Long>()
            for (i in 0 until coreCount) {
                val f = File("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq")
                if (f.exists() && f.canRead()) {
                    f.readText().trim().toLongOrNull()?.let { if (it > 0) freqsKhz.add(it) }
                }
            }
            if (freqsKhz.isEmpty()) {
                MetricValue.Unavailable(reason = "CPU frequency sysfs node restricted")
            } else {
                val avgMhz = (freqsKhz.average() / 1000.0).toInt()
                MetricValue.Available(avgMhz, source = "cpufreq sysfs")
            }
        } catch (_: Exception) {
            MetricValue.Unavailable(reason = "CPU frequency sysfs node restricted")
        }
    }
}
