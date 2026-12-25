package com.gamebooster.app.presentation.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamebooster.app.domain.model.AppSettings
import com.gamebooster.app.domain.model.GamingMode
import com.gamebooster.app.domain.model.SystemMetrics
import com.gamebooster.app.domain.model.TelemetryHistory
import com.gamebooster.app.domain.repository.MonitoringRepository
import com.gamebooster.app.domain.repository.SettingsRepository
import com.gamebooster.app.domain.usecase.ApplyGamingModeUseCase
import com.gamebooster.app.service.FloatingHudService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val metrics: SystemMetrics? = null,
    val history: TelemetryHistory = TelemetryHistory(),
    val settings: AppSettings = AppSettings(),
    val isHudRunning: Boolean = false
)

class HomeViewModel(
    private val monitoringRepository: MonitoringRepository,
    private val settingsRepository: SettingsRepository,
    private val applyGamingModeUseCase: ApplyGamingModeUseCase
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        monitoringRepository.latestMetrics,
        monitoringRepository.history,
        settingsRepository.settings,
        FloatingHudService.isRunning
    ) { metrics, history, settings, hudRunning ->
        HomeUiState(
            metrics = metrics,
            history = history,
            settings = settings,
            isHudRunning = hudRunning
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { s ->
                monitoringRepository.startMonitoring(s.effectiveMonitorIntervalMs)
                monitoringRepository.updateInterval(s.effectiveMonitorIntervalMs)
            }
        }
    }

    fun refreshNow() {
        viewModelScope.launch {
            monitoringRepository.sampleNow()
        }
    }

    fun selectMode(mode: GamingMode) {
        viewModelScope.launch {
            applyGamingModeUseCase(mode, uiState.value.settings.customRefreshRateMs)
        }
    }

    fun setHudEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateHudConfig { it.copy(enabled = enabled) }
        }
    }
}
