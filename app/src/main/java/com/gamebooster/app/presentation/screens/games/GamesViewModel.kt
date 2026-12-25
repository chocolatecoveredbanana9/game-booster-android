package com.gamebooster.app.presentation.screens.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamebooster.app.domain.model.AppSettings
import com.gamebooster.app.domain.model.DiscoveredApp
import com.gamebooster.app.domain.model.GameEntry
import com.gamebooster.app.domain.model.GamingMode
import com.gamebooster.app.domain.repository.GameRepository
import com.gamebooster.app.domain.repository.SettingsRepository
import com.gamebooster.app.domain.usecase.ApplyGamingModeUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GamesUiState(
    val library: List<GameEntry> = emptyList(),
    val discoveredApps: List<DiscoveredApp> = emptyList(),
    val isDiscovering: Boolean = false,
    val showOnlyDetectedGames: Boolean = true,
    val searchQuery: String = "",
    val settings: AppSettings = AppSettings(),
    val statusMessage: String? = null
)

class GamesViewModel(
    private val gameRepository: GameRepository,
    private val settingsRepository: SettingsRepository,
    private val applyGamingModeUseCase: ApplyGamingModeUseCase
) : ViewModel() {

    private val _discovered = MutableStateFlow<List<DiscoveredApp>>(emptyList())
    private val _isDiscovering = MutableStateFlow(false)
    private val _onlyGames = MutableStateFlow(true)
    private val _query = MutableStateFlow("")
    private val _message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<GamesUiState> = combine(
        gameRepository.observeLibrary(),
        _discovered,
        _isDiscovering,
        _onlyGames,
        _query,
        settingsRepository.settings,
        _message
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        GamesUiState(
            library = values[0] as List<GameEntry>,
            discoveredApps = values[1] as List<DiscoveredApp>,
            isDiscovering = values[2] as Boolean,
            showOnlyDetectedGames = values[3] as Boolean,
            searchQuery = values[4] as String,
            settings = values[5] as AppSettings,
            statusMessage = values[6] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GamesUiState()
    )

    fun scanInstalledApps() {
        viewModelScope.launch {
            _isDiscovering.value = true
            val apps = gameRepository.discoverInstalledApps()
            _discovered.value = apps
            _isDiscovering.value = false
        }
    }

    fun setOnlyDetectedGames(onlyGames: Boolean) {
        _onlyGames.value = onlyGames
    }

    fun setSearchQuery(q: String) {
        _query.value = q
    }

    fun addAppToLibrary(app: DiscoveredApp, mode: GamingMode = GamingMode.PERFORMANCE) {
        viewModelScope.launch {
            gameRepository.addGame(
                GameEntry(
                    packageName = app.packageName,
                    appName = app.appName,
                    assignedMode = mode,
                    isAutoDetectedGame = app.isDetectedGame,
                    autoLaunchHud = uiState.value.settings.autoActivateHudOnGameLaunch
                )
            )
            _discovered.value = _discovered.value.map {
                if (it.packageName == app.packageName) it.copy(isInLibrary = true) else it
            }
            _message.value = "Added ${app.appName} to My Games"
        }
    }

    fun removeFromLibrary(packageName: String, appName: String) {
        viewModelScope.launch {
            gameRepository.removeGame(packageName)
            _discovered.value = _discovered.value.map {
                if (it.packageName == packageName) it.copy(isInLibrary = false) else it
            }
            _message.value = "Removed $appName"
        }
    }

    fun updateGameMode(packageName: String, mode: GamingMode) {
        viewModelScope.launch {
            gameRepository.updateGameMode(packageName, mode)
        }
    }

    fun updateGameAutoHud(packageName: String, enabled: Boolean) {
        viewModelScope.launch {
            gameRepository.updateAutoHud(packageName, enabled)
        }
    }

    fun prepareLaunch(entry: GameEntry, onReadyToLaunch: (shouldStartHud: Boolean) -> Unit) {
        viewModelScope.launch {
            applyGamingModeUseCase(entry.assignedMode, uiState.value.settings.customRefreshRateMs)
            gameRepository.recordLaunch(entry.packageName)
            val shouldHud = entry.autoLaunchHud && uiState.value.settings.autoActivateHudOnGameLaunch
            if (shouldHud) {
                settingsRepository.updateHudConfig { it.copy(enabled = true) }
            }
            onReadyToLaunch(shouldHud)
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
