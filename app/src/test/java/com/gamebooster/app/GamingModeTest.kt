package com.gamebooster.app

import com.gamebooster.app.domain.model.GamingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GamingModeTest {
    @Test
    fun modesHaveOrderedIntervals() {
        assertTrue(GamingMode.PERFORMANCE.monitorIntervalMs < GamingMode.BALANCED.monitorIntervalMs)
        assertTrue(GamingMode.BALANCED.monitorIntervalMs < GamingMode.LOW_POWER.monitorIntervalMs)
    }

    @Test
    fun fromNameDefaultsToBalanced() {
        assertEquals(GamingMode.BALANCED, GamingMode.fromName("UNKNOWN_VALUE"))
        assertEquals(GamingMode.BALANCED, GamingMode.fromName(null))
        assertEquals(GamingMode.PERFORMANCE, GamingMode.fromName("PERFORMANCE"))
    }
}
