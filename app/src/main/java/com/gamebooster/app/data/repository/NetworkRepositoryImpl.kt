package com.gamebooster.app.data.repository

import com.gamebooster.app.data.database.dao.DiagnosticHistoryDao
import com.gamebooster.app.data.database.entity.DiagnosticLogEntity
import com.gamebooster.app.domain.model.NetworkDiagnosticResult
import com.gamebooster.app.domain.model.NetworkInfoSnapshot
import com.gamebooster.app.domain.model.NetworkStability
import com.gamebooster.app.domain.model.SecurityReport
import com.gamebooster.app.domain.model.ServerLatencyResult
import com.gamebooster.app.domain.model.TestServer
import com.gamebooster.app.domain.repository.NetworkRepository
import com.gamebooster.app.domain.repository.SecurityRepository
import com.gamebooster.app.domain.usecase.CalculateSecurityReportUseCase
import com.gamebooster.app.monitoring.network.NetworkDiagnosticsRunner
import com.gamebooster.app.monitoring.network.NetworkMonitor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NetworkRepositoryImpl(
    private val networkMonitor: NetworkMonitor,
    private val diagnosticsRunner: NetworkDiagnosticsRunner,
    private val historyDao: DiagnosticHistoryDao
) : NetworkRepository {

    override val availableServers: List<TestServer>
        get() = diagnosticsRunner.testServers

    override fun getNetworkInfo(): NetworkInfoSnapshot = networkMonitor.readInfo()

    override suspend fun pingServerOnce(server: TestServer, timeoutMs: Int): Long? =
        diagnosticsRunner.pingTcpOnce(server.host, server.port, timeoutMs)

    override suspend fun compareAllServers(probesPerServer: Int): List<ServerLatencyResult> =
        diagnosticsRunner.compareServers(probesPerServer)

    override suspend fun runFullDiagnostic(
        server: TestServer,
        includeSpeedTest: Boolean
    ): NetworkDiagnosticResult {
        val result = diagnosticsRunner.runFullDiagnostic(
            server = server,
            pingProbes = 6,
            includeSpeedTest = includeSpeedTest
        )
        historyDao.insert(
            DiagnosticLogEntity(
                timestampMs = result.timestampMs,
                serverId = result.server.id,
                serverName = result.server.name,
                serverHost = result.server.host,
                serverRegion = result.server.region,
                pingMs = result.pingMs,
                minPingMs = result.minPingMs,
                maxPingMs = result.maxPingMs,
                jitterMs = result.jitterMs,
                packetLossPercent = result.packetLossPercent,
                downloadMbps = result.downloadMbps,
                uploadMbps = result.uploadMbps,
                stability = result.stability.name,
                errorMessage = result.errorMessage
            )
        )
        historyDao.trimOld(30)
        return result
    }

    override fun observeRecentDiagnostics(): Flow<List<NetworkDiagnosticResult>> =
        historyDao.observeRecent(10).map { rows ->
            rows.map { row ->
                val server = availableServers.firstOrNull { it.id == row.serverId }
                    ?: TestServer(
                        id = row.serverId,
                        name = row.serverName,
                        host = row.serverHost,
                        region = row.serverRegion,
                        description = ""
                    )
                val stability = NetworkStability.entries.firstOrNull { it.name == row.stability }
                    ?: NetworkStability.OFFLINE
                NetworkDiagnosticResult(
                    timestampMs = row.timestampMs,
                    server = server,
                    pingMs = row.pingMs,
                    minPingMs = row.minPingMs,
                    maxPingMs = row.maxPingMs,
                    jitterMs = row.jitterMs,
                    packetLossPercent = row.packetLossPercent,
                    downloadMbps = row.downloadMbps,
                    uploadMbps = row.uploadMbps,
                    stability = stability,
                    errorMessage = row.errorMessage
                )
            }
        }
}

class SecurityRepositoryImpl(
    private val networkMonitor: NetworkMonitor,
    private val reportUseCase: CalculateSecurityReportUseCase = CalculateSecurityReportUseCase()
) : SecurityRepository {
    override fun inspectCurrentConnection(): SecurityReport {
        val info = networkMonitor.readInfo()
        return reportUseCase(info)
    }
}
