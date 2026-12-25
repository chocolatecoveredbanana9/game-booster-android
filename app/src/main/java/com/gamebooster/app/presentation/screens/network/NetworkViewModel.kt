package com.gamebooster.app.presentation.screens.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamebooster.app.domain.model.AppSettings
import com.gamebooster.app.domain.model.NetworkDiagnosticResult
import com.gamebooster.app.domain.model.NetworkInfoSnapshot
import com.gamebooster.app.domain.model.ServerLatencyResult
import com.gamebooster.app.domain.model.TestServer
import com.gamebooster.app.domain.repository.NetworkRepository
import com.gamebooster.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NetworkUiState(
    val info: NetworkInfoSnapshot? = null,
    val servers: List<TestServer> = emptyList(),
    val selectedServerId: String = "cloudflare",
    val autoSelectServer: Boolean = true,
    val serverComparison: List<ServerLatencyResult> = emptyList(),
    val latestDiagnostic: NetworkDiagnosticResult? = null,
    val recentHistory: List<NetworkDiagnosticResult> = emptyList(),
    val isTesting: Boolean = false,
    val isComparing: Boolean = false,
    val statusNote: String? = null
)

class NetworkViewModel(
    private val networkRepository: NetworkRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _info = MutableStateFlow<NetworkInfoSnapshot?>(null)
    private val _comparison = MutableStateFlow<List<ServerLatencyResult>>(emptyList())
    private val _latestDiag = MutableStateFlow<NetworkDiagnosticResult?>(null)
    private val _isTesting = MutableStateFlow(false)
    private val _isComparing = MutableStateFlow(false)
    private val _statusNote = MutableStateFlow<String?>(null)

    val uiState: StateFlow<NetworkUiState> = combine(
        _info,
        settingsRepository.settings,
        _comparison,
        _latestDiag,
        networkRepository.observeRecentDiagnostics(),
        _isTesting,
        _isComparing,
        _statusNote
    ) { values ->
        val settings = values[1] as AppSettings
        @Suppress("UNCHECKED_CAST")
        NetworkUiState(
            info = values[0] as NetworkInfoSnapshot?,
            servers = networkRepository.availableServers,
            selectedServerId = settings.selectedTestServerId,
            autoSelectServer = settings.autoSelectLowestLatencyServer,
            serverComparison = values[2] as List<ServerLatencyResult>,
            latestDiagnostic = values[3] as NetworkDiagnosticResult?,
            recentHistory = values[4] as List<NetworkDiagnosticResult>,
            isTesting = values[5] as Boolean,
            isComparing = values[6] as Boolean,
            statusNote = values[7] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NetworkUiState(servers = networkRepository.availableServers)
    )

    init {
        refreshNetworkInfo()
    }

    fun refreshNetworkInfo() {
        _info.value = networkRepository.getNetworkInfo()
    }

    fun selectServer(serverId: String) {
        viewModelScope.launch {
            settingsRepository.setSelectedTestServer(serverId)
            settingsRepository.setAutoSelectServer(false)
        }
    }

    fun setAutoSelect(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoSelectServer(enabled)
        }
    }

    fun compareServers() {
        viewModelScope.launch {
            refreshNetworkInfo()
            if (_info.value?.isConnected != true) {
                _statusNote.value = "No active internet connection. Connect and try again."
                return@launch
            }
            _isComparing.value = true
            _statusNote.value = "Probing all test endpoints (TCP 443)..."
            val results = networkRepository.compareAllServers(probesPerServer = 3)
            _comparison.value = results
            val best = results.firstOrNull { it.latencyMs != null }
            if (best != null && uiState.value.autoSelectServer) {
                settingsRepository.setSelectedTestServer(best.server.id)
                _statusNote.value = "Recommended lowest-latency test server: ${best.server.name} (${best.latencyMs} ms)"
            } else if (best == null) {
                _statusNote.value = "All test endpoints timed out."
            } else {
                _statusNote.value = "Comparison complete."
            }
            _isComparing.value = false
        }
    }

    fun runDiagnostic(includeSpeedTest: Boolean = true) {
        viewModelScope.launch {
            refreshNetworkInfo()
            if (_info.value?.isConnected != true) {
                _statusNote.value = "No active internet connection. Cannot run diagnostic."
                return@launch
            }
            _isTesting.value = true
            _statusNote.value = if (includeSpeedTest) {
                "Running TCP ping, jitter, loss & controlled HTTPS speed test..."
            } else {
                "Running TCP ping, jitter & packet loss test..."
            }

            val servers = networkRepository.availableServers
            val target = servers.firstOrNull { it.id == uiState.value.selectedServerId } ?: servers.first()
            val result = networkRepository.runFullDiagnostic(target, includeSpeedTest)
            _latestDiag.value = result
            _statusNote.value = result.errorMessage ?: "Diagnostic completed for ${target.name}."
            _isTesting.value = false
        }
    }
}
