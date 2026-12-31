package com.gtpanel.module

import com.gtpanel.module.ui.MetricFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MetricFormatTest {

    @Test
    fun `missing values are shown as dashes`() {
        assertEquals("--", MetricFormat.value(null))
        assertEquals("--", MetricFormat.value(-1))
        assertEquals("0", MetricFormat.value(0))
    }

    @Test
    fun `battery percent uses the scale`() {
        assertEquals(82, MetricFormat.batteryPercent(82, 100))
        assertEquals(50, MetricFormat.batteryPercent(100, 200))
        assertEquals(100, MetricFormat.batteryPercent(120, 100))
        assertNull(MetricFormat.batteryPercent(-1, 100))
        assertNull(MetricFormat.batteryPercent(50, 0))
    }
}
