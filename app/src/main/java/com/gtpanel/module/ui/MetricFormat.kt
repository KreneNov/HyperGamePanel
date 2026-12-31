package com.gtpanel.module.ui

object MetricFormat {
    const val UNKNOWN = "--"

    /** Game Turbo reports -1 when a metric is unavailable. */
    fun value(raw: Int?): String = if (raw == null || raw < 0) UNKNOWN else raw.toString()

    fun batteryPercent(level: Int, scale: Int): Int? {
        if (level < 0 || scale <= 0) return null
        return Math.round(level * 100f / scale).coerceIn(0, 100)
    }
}
