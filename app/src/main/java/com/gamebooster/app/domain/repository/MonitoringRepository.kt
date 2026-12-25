package com.gamebooster.app.domain.repository

import com.gamebooster.app.domain.model.SystemMetrics
import com.gamebooster.app.domain.model.TelemetryHistory
import kotlinx.coroutines.flow.StateFlow

interface MonitoringRepository {
    val latestMetrics: StateFlow<SystemMetrics?>
    val history: StateFlow<TelemetryHistory>
    suspend fun sampleNow(): SystemMetrics
    fun startMonitoring(intervalMs: Long)
    fun updateInterval(intervalMs: Long)
    fun stopMonitoring()
}
