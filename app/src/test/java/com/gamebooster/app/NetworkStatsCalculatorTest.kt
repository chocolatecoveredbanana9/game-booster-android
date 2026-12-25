package com.gamebooster.app

import com.gamebooster.app.domain.model.NetworkStability
import com.gamebooster.app.domain.usecase.NetworkStatsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NetworkStatsCalculatorTest {
    @Test
    fun calculateJitter_returnsNullForSingleSample() {
        assertNull(NetworkStatsCalculator.calculateJitterMs(emptyList()))
        assertNull(NetworkStatsCalculator.calculateJitterMs(listOf(25L)))
    }

    @Test
    fun calculateJitter_computesMeanAbsoluteDifference() {
        val jitter = NetworkStatsCalculator.calculateJitterMs(listOf(20L, 30L, 25L, 35L))
        // diffs: |30-20|=10, |25-30|=5, |35-25|=10 -> avg = 25/3 = 8.333...
        assertEquals(8.33f, jitter!!, 0.05f)
    }

    @Test
    fun calculatePacketLoss_computesPercentage() {
        assertEquals(0f, NetworkStatsCalculator.calculatePacketLossPercent(6, 6), 0.01f)
        assertEquals(50f, NetworkStatsCalculator.calculatePacketLossPercent(6, 3), 0.01f)
        assertEquals(100f, NetworkStatsCalculator.calculatePacketLossPercent(6, 0), 0.01f)
    }

    @Test
    fun evaluateStability_classifiesAccurately() {
        assertEquals(NetworkStability.OFFLINE, NetworkStatsCalculator.evaluateStability(null, null, 100f))
        assertEquals(NetworkStability.EXCELLENT, NetworkStatsCalculator.evaluateStability(18L, 3f, 0f))
        assertEquals(NetworkStability.GOOD, NetworkStatsCalculator.evaluateStability(65L, 8f, 0f))
        assertEquals(NetworkStability.FAIR, NetworkStatsCalculator.evaluateStability(120L, 15f, 2f))
        assertEquals(NetworkStability.POOR, NetworkStatsCalculator.evaluateStability(200L, 20f, 0f))
    }
}
