package com.gamebooster.app.di

import android.content.Context
import com.gamebooster.app.data.database.GameBoosterDatabase
import com.gamebooster.app.data.datastore.PreferencesDataStore
import com.gamebooster.app.data.repository.GameRepositoryImpl
import com.gamebooster.app.data.repository.MonitoringRepositoryImpl
import com.gamebooster.app.data.repository.NetworkRepositoryImpl
import com.gamebooster.app.data.repository.SecurityRepositoryImpl
import com.gamebooster.app.data.repository.SettingsRepositoryImpl
import com.gamebooster.app.domain.repository.GameRepository
import com.gamebooster.app.domain.repository.MonitoringRepository
import com.gamebooster.app.domain.repository.NetworkRepository
import com.gamebooster.app.domain.repository.SecurityRepository
import com.gamebooster.app.domain.repository.SettingsRepository
import com.gamebooster.app.domain.usecase.ApplyGamingModeUseCase
import com.gamebooster.app.domain.usecase.CalculateSecurityReportUseCase
import com.gamebooster.app.monitoring.battery.BatteryMonitor
import com.gamebooster.app.monitoring.cpu.CpuMonitor
import com.gamebooster.app.monitoring.gpu.GpuMonitor
import com.gamebooster.app.monitoring.memory.MemoryMonitor
import com.gamebooster.app.monitoring.network.NetworkDiagnosticsRunner
import com.gamebooster.app.monitoring.network.NetworkMonitor
import com.gamebooster.app.monitoring.temperature.TemperatureMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Clean manual dependency injection container wired to the Application lifecycle.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val containerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val database: GameBoosterDatabase = GameBoosterDatabase.getInstance(appContext)
    val preferencesDataStore: PreferencesDataStore = PreferencesDataStore(appContext)

    private val cpuMonitor = CpuMonitor()
    private val gpuMonitor = GpuMonitor()
    private val memoryMonitor = MemoryMonitor(appContext)
    private val batteryMonitor = BatteryMonitor(appContext)
    private val temperatureMonitor = TemperatureMonitor(appContext)
    private val networkMonitor = NetworkMonitor(appContext)
    private val diagnosticsRunner = NetworkDiagnosticsRunner()

    @Volatile
    private var selectedServerHost: Pair<String, Int> = "1.1.1.1" to 443

    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(preferencesDataStore)

    val gameRepository: GameRepository = GameRepositoryImpl(appContext, database.gameDao())

    val monitoringRepository: MonitoringRepository = MonitoringRepositoryImpl(
        cpuMonitor = cpuMonitor,
        gpuMonitor = gpuMonitor,
        memoryMonitor = memoryMonitor,
        batteryMonitor = batteryMonitor,
        temperatureMonitor = temperatureMonitor,
        networkMonitor = networkMonitor,
        diagnosticsRunner = diagnosticsRunner,
        serverHostProvider = { selectedServerHost }
    )

    val networkRepository: NetworkRepository = NetworkRepositoryImpl(
        networkMonitor = networkMonitor,
        diagnosticsRunner = diagnosticsRunner,
        historyDao = database.diagnosticHistoryDao()
    )

    val securityReportUseCase = CalculateSecurityReportUseCase()

    val securityRepository: SecurityRepository = SecurityRepositoryImpl(
        networkMonitor = networkMonitor,
        reportUseCase = securityReportUseCase
    )

    val applyGamingModeUseCase = ApplyGamingModeUseCase(
        settingsRepository = settingsRepository,
        monitoringRepository = monitoringRepository
    )

    init {
        containerScope.launch {
            settingsRepository.settings.collect { settings ->
                val server = networkRepository.availableServers
                    .firstOrNull { it.id == settings.selectedTestServerId }
                    ?: networkRepository.availableServers.first()
                selectedServerHost = server.host to server.port
                monitoringRepository.updateInterval(settings.effectiveMonitorIntervalMs)
            }
        }
    }
}
