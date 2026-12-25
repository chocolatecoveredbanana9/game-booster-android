package com.gamebooster.app.domain.usecase

import com.gamebooster.app.domain.model.NetworkStability
import kotlin.math.abs

/**
 * Pure Kotlin statistical calculations for ping, jitter, packet loss, and stability rating.
 */
object NetworkStatsCalculator {

    fun calculateJitterMs(rttsMs: List<Long>): Float? {
        if (rttsMs.size < 2) return null
        var diffSum = 0.0
        for (i in 1 until rttsMs.size) {
            diffSum += abs(rttsMs[i] - rttsMs[i - 1]).toDouble()
        }
        return (diffSum / (rttsMs.size - 1)).toFloat()
    }

    fun calculatePacketLossPercent(sent: Int, received: Int): Float {
        if (sent <= 0) return 0f
        val lost = (sent - received).coerceAtLeast(0)
        return (lost.toFloat() / sent.toFloat()) * 100f
    }

    fun evaluateStability(
        avgPingMs: Long?,
        jitterMs: Float?,
        packetLossPercent: Float
    ): NetworkStability {
        if (avgPingMs == null) return NetworkStability.OFFLINE
        val j = jitterMs ?: 0f
        return when {
            packetLossPercent >= 15f || avgPingMs > 180 || j > 50f -> NetworkStability.POOR
            packetLossPercent >= 5f || avgPingMs > 100 || j > 25f -> NetworkStability.FAIR
            packetLossPercent > 0f || avgPingMs > 50 || j > 12f -> NetworkStability.GOOD
            else -> NetworkStability.EXCELLENT
        }
    }
}
