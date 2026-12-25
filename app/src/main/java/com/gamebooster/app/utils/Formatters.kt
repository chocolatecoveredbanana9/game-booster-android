package com.gamebooster.app.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    fun formatBytesGb(bytes: Long): String {
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        return String.format(Locale.US, "%.2f GB", gb)
    }

    fun formatPercent(value: Float, decimals: Int = 0): String =
        String.format(Locale.US, "%.${decimals}f%%", value.coerceIn(0f, 100f))

    fun formatTemperature(celsius: Float): String =
        String.format(Locale.US, "%.1f°C", celsius)

    fun formatMbps(mbps: Float): String =
        String.format(Locale.US, "%.1f Mbps", mbps)

    fun formatKbpsAsMbps(kbps: Int): String =
        String.format(Locale.US, "%.1f Mbps", kbps / 1000.0)

    fun formatLatency(ms: Long): String = "$ms ms"

    fun formatJitter(ms: Float): String =
        String.format(Locale.US, "%.1f ms", ms)

    fun formatRefreshRate(intervalMs: Long): String =
        if (intervalMs % 1000L == 0L) "${intervalMs / 1000L}s" else "${intervalMs}ms"

    fun formatTimestamp(epochMs: Long): String {
        val sdf = SimpleDateFormat("MMM dd, HH:mm:ss", Locale.US)
        return sdf.format(Date(epochMs))
    }
}
