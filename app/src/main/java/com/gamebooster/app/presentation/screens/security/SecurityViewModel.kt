package com.gamebooster.app.presentation.screens.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamebooster.app.domain.model.SecurityReport
import com.gamebooster.app.domain.repository.SecurityRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SecurityUiState(
    val report: SecurityReport? = null,
    val isScanning: Boolean = false
)

class SecurityViewModel(
    private val securityRepository: SecurityRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SecurityUiState())
    val uiState: StateFlow<SecurityUiState> = _uiState.asStateFlow()

    init {
        runInspection(animate = false)
    }

    fun runInspection(animate: Boolean = true) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isScanning = true)
            if (animate) delay(350)
            val report = securityRepository.inspectCurrentConnection()
            _uiState.value = SecurityUiState(report = report, isScanning = false)
        }
    }
}
