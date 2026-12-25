package com.gamebooster.app.data.repository

import com.gamebooster.app.domain.model.MetricValue
import com.gamebooster.app.domain.model.SystemMetrics
import com.gamebooster.app.domain.model.TelemetryHistory
import com.gamebooster.app.domain.repository.MonitoringRepository
import com.gamebooster.app.monitoring.battery.BatteryMonitor
import com.gamebooster.app.monitoring.cpu.CpuMonitor
import com.gamebooster.app.monitoring.gpu.GpuMonitor
import com.gamebooster.app.monitoring.memory.MemoryMonitor
import com.gamebooster.app.monitoring.network.NetworkDiagnosticsRunner
import com.gamebooster.app.monitoring.network.NetworkMonitor
import com.gamebooster.app.monitoring.temperature.TemperatureMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MonitoringRepositoryImpl(
    private val cpuMonitor: CpuMonitor,
    private val gpuMonitor: GpuMonitor,
    private val memoryMonitor: MemoryMonitor,
    private val batteryMonitor: BatteryMonitor,
    private val temperatureMonitor: TemperatureMonitor,
    private val networkMonitor: NetworkMonitor,
    private val diagnosticsRunner: NetworkDiagnosticsRunner,
    private val serverHostProvider: () -> Pair<String, Int> = { "1.1.1.1" to 443 }
) : MonitoringRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitoringJob: Job? = null
    @Volatile
    private var currentIntervalMs: Long = 2_000L
    private var lastPingTimeMs: Long = 0L
    private var cachedLatency: MetricValue<Long> = MetricValue.Unavailable("Measuring...", "MEASURING...")

    private val _latestMetrics = MutableStateFlow<SystemMetrics?>(null)
    override val latestMetrics: StateFlow<SystemMetrics?> = _latestMetrics.asStateFlow()

    private val _history = MutableStateFlow(TelemetryHistory())
    override val history: StateFlow<TelemetryHistory> = _history.asStateFlow()

    private val maxHistoryPoints = 30

    override suspend fun sampleNow(): SystemMetrics = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val battery = batteryMonitor.read()
        val memory = memoryMonitor.read()
        val cpu = cpuMonitor.read()
        val gpu = gpuMonitor.read()
        val temperature = temperatureMonitor.read()
        val netInfo = networkMonitor.readInfo()

        // Throttle real TCP ping probe to avoid excessive network wakeups
        val pingThrottle = (currentIntervalMs * 2L).coerceAtLeast(4_000L)
        if (!netInfo.isConnected) {
            cachedLatency = MetricValue.Unavailable("No internet connection", "OFFLINE")
        } else if (now - lastPingTimeMs >= pingThrottle) {
            lastPingTimeMs = now
            val (host, port) = serverHostProvider()
            val ping = diagnosticsRunner.pingTcpOnce(host, port, 1800)
            cachedLatency = if (ping != null) {
                MetricValue.Available(ping, "TCP $host:$port")
            } else {
                MetricValue.Unavailable("Ping endpoint unreachable", "TIMEOUT")
            }
        }

        val snapshot = SystemMetrics(
            timestampMs = now,
            battery = battery,
            memory = memory,
            cpu = cpu,
            gpu = gpu,
            temperature = temperature,
            networkType = netInfo.connectionType.label,
            isConnected = netInfo.isConnected,
            latencyMs = cachedLatency
        )

        _latestMetrics.value = snapshot
        _history.update { prev ->
            TelemetryHistory(
                ramUsagePercent = (prev.ramUsagePercent + memory.usedPercent).takeLast(maxHistoryPoints),
                batteryTempC = battery.temperatureCelsius.getOrNull()?.let {
                    (prev.batteryTempC + it).takeLast(maxHistoryPoints)
                } ?: prev.batteryTempC,
                cpuUsagePercent = cpu.usagePercent.getOrNull()?.let {
                    (prev.cpuUsagePercent + it).takeLast(maxHistoryPoints)
                } ?: prev.cpuUsagePercent,
                latencyMs = cachedLatency.getOrNull()?.let {
                    (prev.latencyMs + it.toFloat()).takeLast(maxHistoryPoints)
                } ?: prev.latencyMs
            )
        }
        snapshot
    }

    override fun startMonitoring(intervalMs: Long) {
        currentIntervalMs = intervalMs.coerceAtLeast(1_000L)
        if (monitoringJob?.isActive == true) return
        monitoringJob = scope.launch {
            while (isActive) {
                sampleNow()
                delay(currentIntervalMs)
            }
        }
    }

    override fun updateInterval(intervalMs: Long) {
        currentIntervalMs = intervalMs.coerceAtLeast(1_000L)
    }

    override fun stopMonitoring() {
        monitoringJob?.cancel()
        monitoringJob = null
    }
}
