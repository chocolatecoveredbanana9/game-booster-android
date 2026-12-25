package com.gamebooster.app.domain.repository

import com.gamebooster.app.domain.model.AppSettings
import com.gamebooster.app.domain.model.AppThemeStyle
import com.gamebooster.app.domain.model.GamingMode
import com.gamebooster.app.domain.model.HudConfig
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setActiveMode(mode: GamingMode)
    suspend fun setDefaultMode(mode: GamingMode)
    suspend fun setCustomRefreshRate(intervalMs: Long?)
    suspend fun setAutoActivateHudOnGameLaunch(enabled: Boolean)
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setSelectedTestServer(serverId: String)
    suspend fun setAutoSelectServer(enabled: Boolean)
    suspend fun setThemeStyle(style: AppThemeStyle)
    suspend fun updateHudConfig(transform: (HudConfig) -> HudConfig)
}
