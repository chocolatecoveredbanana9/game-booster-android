package com.gamebooster.app.presentation.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamebooster.app.domain.model.AppSettings
import com.gamebooster.app.domain.model.AppThemeStyle
import com.gamebooster.app.domain.model.GamingMode
import com.gamebooster.app.domain.model.HudPositionPreset
import com.gamebooster.app.domain.repository.MonitoringRepository
import com.gamebooster.app.domain.repository.SettingsRepository
import com.gamebooster.app.service.FloatingHudService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val isHudRunning: Boolean = false
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val monitoringRepository: MonitoringRepository
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        FloatingHudService.isRunning
    ) { settings, hudRunning ->
        SettingsUiState(settings, hudRunning)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setHudEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateHudConfig { it.copy(enabled = enabled) }
        }
    }

    fun setHudAlpha(alpha: Float) {
        viewModelScope.launch {
            settingsRepository.updateHudConfig { it.copy(alpha = alpha) }
        }
    }

    fun setHudScale(scale: Float) {
        viewModelScope.launch {
            settingsRepository.updateHudConfig { it.copy(scale = scale) }
        }
    }

    fun setHudCompact(compact: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateHudConfig { it.copy(compactMode = compact, hiddenToPill = false) }
        }
    }

    fun setHudHiddenPill(hidden: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateHudConfig { it.copy(hiddenToPill = hidden) }
        }
    }

    fun applyHudPositionPreset(preset: HudPositionPreset, screenWidthPx: Int, screenHeightPx: Int) {
        val x = when (preset) {
            HudPositionPreset.TOP_LEFT, HudPositionPreset.BOTTOM_LEFT -> 24
            HudPositionPreset.TOP_RIGHT, HudPositionPreset.BOTTOM_RIGHT -> (screenWidthPx - 360).coerceAtLeast(24)
        }
        val y = when (preset) {
            HudPositionPreset.TOP_LEFT, HudPositionPreset.TOP_RIGHT -> 160
            HudPositionPreset.BOTTOM_LEFT, HudPositionPreset.BOTTOM_RIGHT -> (screenHeightPx - 460).coerceAtLeast(200)
        }
        viewModelScope.launch {
            settingsRepository.updateHudConfig { it.copy(positionX = x, positionY = y) }
        }
    }

    fun toggleHudMetric(metric: String, enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateHudConfig { cfg ->
                when (metric) {
                    "cpu" -> cfg.copy(showCpu = enabled)
                    "gpu" -> cfg.copy(showGpu = enabled)
                    "ram" -> cfg.copy(showRam = enabled)
                    "battery" -> cfg.copy(showBattery = enabled)
                    "temp" -> cfg.copy(showTemperature = enabled)
                    "ping" -> cfg.copy(showPing = enabled)
                    else -> cfg
                }
            }
        }
    }

    fun setAutoActivateHudOnGameLaunch(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoActivateHudOnGameLaunch(enabled)
        }
    }

    fun setDefaultMode(mode: GamingMode) {
        viewModelScope.launch {
            settingsRepository.setDefaultMode(mode)
        }
    }

    fun setRefreshRate(intervalMs: Long?) {
        viewModelScope.launch {
            settingsRepository.setCustomRefreshRate(intervalMs)
            monitoringRepository.updateInterval(intervalMs ?: uiState.value.settings.activeMode.monitorIntervalMs)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNotificationsEnabled(enabled)
        }
    }

    fun setThemeStyle(style: AppThemeStyle) {
        viewModelScope.launch {
            settingsRepository.setThemeStyle(style)
        }
    }
}
