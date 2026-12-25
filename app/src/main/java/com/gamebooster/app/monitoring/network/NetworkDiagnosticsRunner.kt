package com.gamebooster.app.monitoring.network

import android.os.SystemClock
import com.gamebooster.app.domain.model.NetworkDiagnosticResult
import com.gamebooster.app.domain.model.NetworkStability
import com.gamebooster.app.domain.model.ServerLatencyResult
import com.gamebooster.app.domain.model.TestServer
import com.gamebooster.app.domain.usecase.NetworkStatsCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

/**
 * Performs legitimate TCP RTT latency measurements and controlled HTTPS throughput tests.
 * Selecting a test server changes ONLY the diagnostic target — it never alters real game servers.
 */
class NetworkDiagnosticsRunner {

    val testServers: List<TestServer> = listOf(
        TestServer(
            id = "cloudflare",
            name = "Cloudflare Edge",
            host = "1.1.1.1",
            port = 443,
            region = "Anycast Global",
            description = "Closest Cloudflare edge PoP (TCP 443)"
        ),
        TestServer(
            id = "google",
            name = "Google DNS",
            host = "8.8.8.8",
            port = 443,
            region = "Anycast Global",
            description = "Closest Google Public DNS PoP (TCP 443)"
        ),
        TestServer(
            id = "quad9",
            name = "Quad9",
            host = "9.9.9.9",
            port = 443,
            region = "Anycast Global",
            description = "Closest Quad9 node (TCP 443)"
        ),
        TestServer(
            id = "opendns",
            name = "Cisco OpenDNS",
            host = "208.67.222.222",
            port = 443,
            region = "Anycast Global",
            description = "Closest OpenDNS resolver (TCP 443)"
        )
    )

    suspend fun pingTcpOnce(host: String, port: Int = 443, timeoutMs: Int = 2500): Long? =
        withContext(Dispatchers.IO) {
            var socket: Socket? = null
            try {
                socket = Socket()
                val startNs = SystemClock.elapsedRealtimeNanos()
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                val endNs = SystemClock.elapsedRealtimeNanos()
                ((endNs - startNs) / 1_000_000L).coerceAtLeast(1L)
            } catch (_: Exception) {
                null
            } finally {
                try {
                    socket?.close()
                } catch (_: Exception) {
                }
            }
        }

    suspend fun compareServers(probesPerServer: Int = 3): List<ServerLatencyResult> =
        coroutineScope {
            testServers.map { server ->
                async(Dispatchers.IO) {
                    val rtts = mutableListOf<Long>()
                    repeat(probesPerServer) {
                        pingTcpOnce(server.host, server.port, 2000)?.let { rtts.add(it) }
                    }
                    val loss = NetworkStatsCalculator.calculatePacketLossPercent(probesPerServer, rtts.size)
                    ServerLatencyResult(
                        server = server,
                        latencyMs = if (rtts.isNotEmpty()) rtts.average().toLong() else null,
                        jitterMs = NetworkStatsCalculator.calculateJitterMs(rtts),
                        packetLossPercent = loss,
                        error = if (rtts.isEmpty()) "Unreachable" else null
                    )
                }
            }.awaitAll().sortedBy { it.latencyMs ?: Long.MAX_VALUE }
        }

    suspend fun runFullDiagnostic(
        server: TestServer,
        pingProbes: Int = 6,
        includeSpeedTest: Boolean = true
    ): NetworkDiagnosticResult = withContext(Dispatchers.IO) {
        val rtts = mutableListOf<Long>()
        repeat(pingProbes) {
            pingTcpOnce(server.host, server.port, 2500)?.let { rtts.add(it) }
        }

        val packetLoss = NetworkStatsCalculator.calculatePacketLossPercent(pingProbes, rtts.size)
        val avgPing = if (rtts.isNotEmpty()) rtts.average().toLong() else null
        val minPing = rtts.minOrNull()
        val maxPing = rtts.maxOrNull()
        val jitter = NetworkStatsCalculator.calculateJitterMs(rtts)
        val stability = NetworkStatsCalculator.evaluateStability(avgPing, jitter, packetLoss)

        var downMbps: Float? = null
        var upMbps: Float? = null
        var errorMsg: String? = null

        if (rtts.isEmpty()) {
            errorMsg = "Could not reach ${server.name} (${server.host}:${server.port}). Check internet connectivity."
        } else if (includeSpeedTest) {
            downMbps = measureDownloadMbps()
            upMbps = measureUploadMbps()
            if (downMbps == null && upMbps == null) {
                errorMsg = "Speed test endpoint unavailable or blocked on this network; ping metrics remain valid."
            }
        }

        NetworkDiagnosticResult(
            timestampMs = System.currentTimeMillis(),
            server = server,
            pingMs = avgPing,
            minPingMs = minPing,
            maxPingMs = maxPing,
            jitterMs = jitter,
            packetLossPercent = packetLoss,
            downloadMbps = downMbps,
            uploadMbps = upMbps,
            stability = if (rtts.isEmpty()) NetworkStability.OFFLINE else stability,
            errorMessage = errorMsg
        )
    }

    /**
     * Controlled 2 MB HTTPS download test via Cloudflare's public speed measurement endpoint.
     */
    private fun measureDownloadMbps(): Float? {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL("https://speed.cloudflare.com/__down?bytes=2000000")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 8000
                useCaches = false
                setRequestProperty("Accept-Encoding", "identity")
            }
            conn.connect()
            if (conn.responseCode !in 200..299) return null

            val buffer = ByteArray(16 * 1024)
            var totalBytes = 0L
            val startNs = SystemClock.elapsedRealtimeNanos()
            conn.inputStream.use { stream ->
                while (true) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    totalBytes += read
                }
            }
            val elapsedSec = (SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000_000.0
            if (totalBytes < 64_000 || elapsedSec <= 0.05) return null
            ((totalBytes * 8.0) / elapsedSec / 1_000_000.0).toFloat()
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Controlled 512 KB HTTPS upload test via Cloudflare's public speed measurement endpoint.
     */
    private fun measureUploadMbps(): Float? {
        var conn: HttpURLConnection? = null
        return try {
            val payloadSize = 512 * 1024
            val payload = ByteArray(payloadSize) { 0x47 }
            val url = URL("https://speed.cloudflare.com/__up")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 5000
                readTimeout = 8000
                setFixedLengthStreamingMode(payloadSize)
                setRequestProperty("Content-Type", "application/octet-stream")
            }
            val startNs = SystemClock.elapsedRealtimeNanos()
            val out: OutputStream = conn.outputStream
            var offset = 0
            val chunk = 16 * 1024
            while (offset < payloadSize) {
                val len = minOf(chunk, payloadSize - offset)
                out.write(payload, offset, len)
                offset += len
            }
            out.flush()
            out.close()
            val code = conn.responseCode
            val elapsedSec = (SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000_000.0
            if (code !in 200..299 || elapsedSec <= 0.05) return null
            ((payloadSize * 8.0) / elapsedSec / 1_000_000.0).toFloat()
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
