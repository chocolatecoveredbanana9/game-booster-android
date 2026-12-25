package com.gamebooster.app.monitoring.memory

import android.app.ActivityManager
import android.content.Context
import com.gamebooster.app.domain.model.MemorySnapshot

/**
 * Reads real RAM usage via ActivityManager.MemoryInfo (public Android API).
 */
class MemoryMonitor(context: Context) {
    private val activityManager =
        context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

    fun read(): MemorySnapshot {
        val info = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(info)
        val total = info.totalMem.coerceAtLeast(1L)
        val avail = info.availMem.coerceIn(0L, total)
        val used = (total - avail).coerceAtLeast(0L)
        val pct = ((used.toDouble() / total.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)
        return MemorySnapshot(
            usedBytes = used,
            availableBytes = avail,
            totalBytes = total,
            usedPercent = pct,
            isLowMemory = info.lowMemory
        )
    }
}
