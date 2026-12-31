package com.gtpanel.module.ui

data class VerticalBounds(val top: Int, val bottom: Int)

object PanelGeometry {
    /** Space between the dashboard and whatever is below it. */
    const val GAP_DP = 4f

    /**
     * Area the dashboard may use, in `perf_panel_root` coordinates. It ends above the mode toggle,
     * or above the usage row when that row stays visible.
     */
    fun dashboardArea(
        contentTop: Int,
        contentPaddingTop: Int,
        usageRowTop: Int,
        toggleTop: Int,
        showUsageRow: Boolean,
        gap: Int,
    ): VerticalBounds {
        val top = contentTop + contentPaddingTop
        val limit = contentTop + (if (showUsageRow) usageRowTop else toggleTop) - gap
        return VerticalBounds(top, maxOf(top, limit))
    }
}
