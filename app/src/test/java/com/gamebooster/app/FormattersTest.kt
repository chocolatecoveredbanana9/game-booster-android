package com.gamebooster.app

import com.gamebooster.app.utils.Formatters
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {
    @Test
    fun formatBytesGb_formatsCorrectly() {
        val fourGb = 4L * 1024L * 1024L * 1024L
        assertEquals("4.00 GB", Formatters.formatBytesGb(fourGb))
    }

    @Test
    fun formatPercent_clampsRange() {
        assertEquals("100%", Formatters.formatPercent(145f))
        assertEquals("0%", Formatters.formatPercent(-10f))
        assertEquals("64.5%", Formatters.formatPercent(64.5f, 1))
    }

    @Test
    fun formatRefreshRate_handlesSecondsAndMs() {
        assertEquals("1s", Formatters.formatRefreshRate(1000L))
        assertEquals("5s", Formatters.formatRefreshRate(5000L))
        assertEquals("750ms", Formatters.formatRefreshRate(750L))
    }

    @Test
    fun formatTemperature_formatsOneDecimal() {
        assertEquals("36.5°C", Formatters.formatTemperature(36.5f))
    }
}
