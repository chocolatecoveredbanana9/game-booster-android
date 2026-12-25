package com.gamebooster.app.monitoring.gpu

import com.gamebooster.app.domain.model.GpuSnapshot
import com.gamebooster.app.domain.model.MetricValue
import java.io.File

/**
 * Android does not provide a public API for system-wide GPU utilization.
 * Only checks standard read-only vendor sysfs paths if readable on unlocked/permissive devices;
 * otherwise honestly reports UNAVAILABLE ON THIS DEVICE.
 */
class GpuMonitor {
    private var sysfsChecked = false
    private var readableNode: File? = null

    private val candidateNodes = listOf(
        "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage",
        "/sys/class/kgsl/kgsl-3d0/gpubusy",
        "/sys/class/misc/mali0/device/utilization"
    )

    fun read(): GpuSnapshot {
        if (!sysfsChecked) {
            sysfsChecked = true
            readableNode = candidateNodes
                .map { File(it) }
                .firstOrNull { node ->
                    try {
                        node.exists() && node.canRead() && node.readText().isNotBlank()
                    } catch (_: Exception) {
                        false
                    }
                }
        }

        val node = readableNode ?: return GpuSnapshot(
            usagePercent = MetricValue.Unavailable(
                reason = "Android provides no public API for GPU utilization"
            )
        )

        return try {
            val raw = node.readText().trim()
            val percent = when {
                raw.contains(" ") -> {
                    val parts = raw.split(Regex("\\s+")).mapNotNull { it.toFloatOrNull() }
                    if (parts.size >= 2 && parts[1] > 0f) (parts[0] / parts[1]) * 100f else null
                }
                else -> raw.removeSuffix("%").trim().toFloatOrNull()
            }
            if (percent != null && percent in 0f..100f) {
                GpuSnapshot(MetricValue.Available(percent, source = node.name))
            } else {
                GpuSnapshot(MetricValue.Unavailable(reason = "Unrecognized GPU utilization format"))
            }
        } catch (_: Exception) {
            readableNode = null
            GpuSnapshot(
                usagePercent = MetricValue.Unavailable(
                    reason = "Android provides no public API for GPU utilization"
                )
            )
        }
    }
}
