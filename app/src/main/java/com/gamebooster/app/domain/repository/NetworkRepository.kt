package com.gamebooster.app.domain.repository

import com.gamebooster.app.domain.model.NetworkDiagnosticResult
import com.gamebooster.app.domain.model.NetworkInfoSnapshot
import com.gamebooster.app.domain.model.SecurityReport
import com.gamebooster.app.domain.model.ServerLatencyResult
import com.gamebooster.app.domain.model.TestServer
import kotlinx.coroutines.flow.Flow

interface NetworkRepository {
    val availableServers: List<TestServer>
    fun getNetworkInfo(): NetworkInfoSnapshot
    suspend fun pingServerOnce(server: TestServer, timeoutMs: Int = 2500): Long?
    suspend fun compareAllServers(probesPerServer: Int = 3): List<ServerLatencyResult>
    suspend fun runFullDiagnostic(
        server: TestServer,
        includeSpeedTest: Boolean = true
    ): NetworkDiagnosticResult
    fun observeRecentDiagnostics(): Flow<List<NetworkDiagnosticResult>>
}

interface SecurityRepository {
    fun inspectCurrentConnection(): SecurityReport
}
