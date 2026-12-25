package com.gamebooster.app.data.repository

import com.gamebooster.app.data.datastore.PreferencesDataStore
import com.gamebooster.app.domain.model.AppSettings
import com.gamebooster.app.domain.model.AppThemeStyle
import com.gamebooster.app.domain.model.GamingMode
import com.gamebooster.app.domain.model.HudConfig
import com.gamebooster.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

class SettingsRepositoryImpl(
    private val dataStore: PreferencesDataStore
) : SettingsRepository {
    override val settings: Flow<AppSettings> = dataStore.settingsFlow

    override suspend fun setActiveMode(mode: GamingMode) = dataStore.setActiveMode(mode)

    override suspend fun setDefaultMode(mode: GamingMode) = dataStore.setDefaultMode(mode)

    override suspend fun setCustomRefreshRate(intervalMs: Long?) =
        dataStore.setCustomRefreshRate(intervalMs)

    override suspend fun setAutoActivateHudOnGameLaunch(enabled: Boolean) =
        dataStore.setAutoActivateHudOnGameLaunch(enabled)

    override suspend fun setNotificationsEnabled(enabled: Boolean) =
        dataStore.setNotificationsEnabled(enabled)

    override suspend fun setSelectedTestServer(serverId: String) =
        dataStore.setSelectedTestServer(serverId)

    override suspend fun setAutoSelectServer(enabled: Boolean) =
        dataStore.setAutoSelectServer(enabled)

    override suspend fun setThemeStyle(style: AppThemeStyle) = dataStore.setThemeStyle(style)

    override suspend fun updateHudConfig(transform: (HudConfig) -> HudConfig) =
        dataStore.updateHudConfig(transform)
}
