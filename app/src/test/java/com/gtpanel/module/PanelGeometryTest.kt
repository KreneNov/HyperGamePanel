package com.gtpanel.module

import com.gtpanel.module.ui.PanelGeometry
import com.gtpanel.module.ui.VerticalBounds
import org.junit.Assert.assertEquals
import org.junit.Test

/** Landscape numbers come from the UI dump: root at y=145, usage row at 344, toggle at 441. */
class PanelGeometryTest {

    private fun area(showUsageRow: Boolean, toggleTop: Int = 296) = PanelGeometry.dashboardArea(
        contentTop = 0,
        contentPaddingTop = 21,
        usageRowTop = 199,
        toggleTop = toggleTop,
        showUsageRow = showUsageRow,
        gap = 12,
    )

    @Test
    fun `area ends above the mode toggle`() {
        assertEquals(VerticalBounds(21, 284), area(showUsageRow = false))
    }

    @Test
    fun `area ends above the usage row when it stays visible`() {
        assertEquals(VerticalBounds(21, 187), area(showUsageRow = true))
    }

    @Test
    fun `area is never negative before the first real layout`() {
        assertEquals(VerticalBounds(21, 21), area(showUsageRow = false, toggleTop = 0))
    }
}
