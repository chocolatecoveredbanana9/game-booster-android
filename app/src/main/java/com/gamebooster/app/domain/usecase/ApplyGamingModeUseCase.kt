package com.gamebooster.app.domain.usecase

import com.gamebooster.app.domain.model.GamingMode
import com.gamebooster.app.domain.repository.MonitoringRepository
import com.gamebooster.app.domain.repository.SettingsRepository

class ApplyGamingModeUseCase(
    private val settingsRepository: SettingsRepository,
    private val monitoringRepository: MonitoringRepository
) {
    suspend operator fun invoke(mode: GamingMode, customRefreshRateMs: Long? = null) {
        settingsRepository.setActiveMode(mode)
        monitoringRepository.updateInterval(customRefreshRateMs ?: mode.monitorIntervalMs)
    }
}
