package com.gamebooster.app.presentation.screens.performance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamebooster.app.domain.model.AppSettings
import com.gamebooster.app.domain.model.GamingMode
import com.gamebooster.app.domain.model.SystemMetrics
import com.gamebooster.app.domain.repository.MonitoringRepository
import com.gamebooster.app.domain.repository.SettingsRepository
import com.gamebooster.app.domain.usecase.ApplyGamingModeUseCase
import com.gamebooster.app.service.FloatingHudService
import com.gamebooster.app.service.MonitoringService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PerformanceUiState(
    val settings: AppSettings = AppSettings(),
    val metrics: SystemMetrics? = null,
    val isHudRunning: Boolean = false,
    val isMonitoringServiceRunning: Boolean = false
)

class PerformanceViewModel(
    private val settingsRepository: SettingsRepository,
    private val monitoringRepository: MonitoringRepository,
    private val applyGamingModeUseCase: ApplyGamingModeUseCase
) : ViewModel() {

    val uiState: StateFlow<PerformanceUiState> = combine(
        settingsRepository.settings,
        monitoringRepository.latestMetrics,
        FloatingHudService.isRunning,
        MonitoringService.isRunning
    ) { settings, metrics, hudRunning, monRunning ->
        PerformanceUiState(settings, metrics, hudRunning, monRunning)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PerformanceUiState()
    )

    fun selectMode(mode: GamingMode) {
        viewModelScope.launch {
            applyGamingModeUseCase(mode, null)
            settingsRepository.setCustomRefreshRate(null)
        }
    }

    fun setHudEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateHudConfig { it.copy(enabled = enabled) }
        }
    }

    fun updateHudCompact(compact: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateHudConfig { it.copy(compactMode = compact, hiddenToPill = false) }
        }
    }

    fun updateHudAlpha(alpha: Float) {
        viewModelScope.launch {
            settingsRepository.updateHudConfig { it.copy(alpha = alpha) }
        }
    }

    fun updateHudScale(scale: Float) {
        viewModelScope.launch {
            settingsRepository.updateHudConfig { it.copy(scale = scale) }
        }
    }
}
