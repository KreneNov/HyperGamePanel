package com.gtpanel.module.config

enum class DashboardPosition { TOP, CENTER, BOTTOM }

enum class ThirdMetric { CPU, MEMORY }

data class PanelConfig(
    val enabled: Boolean = true,
    val blurLevel: Int = 0,
    val position: DashboardPosition = DashboardPosition.CENTER,
    val thirdMetric: ThirdMetric = ThirdMetric.CPU,
    val showUsageRow: Boolean = false,
    /** Kind of the active wallpaper. */
    val mediaType: MediaType = MediaType.IMAGE,
    /** Only for moving wallpapers: a still image is already cut to its crop when it is saved. */
    val crop: MediaCrop = MediaCrop(),
    /** Changes with every edit, wallpaper included, so equal values mean nothing has to be reloaded. */
    val updatedAt: Long = 0,
) {
    /** Blur radius in dp, 0 meaning no effect. */
    val blurRadiusDp: Int
        get() = BLUR_RADII_DP[blurLevel.coerceIn(BLUR_RADII_DP.indices)]

    /** Strictly increasing, even if the clock was set back. */
    fun touched(now: Long): PanelConfig = copy(updatedAt = maxOf(now, updatedAt + 1))

    /** Values in the order of [ConfigContract.COLUMNS]. */
    fun toRow(): Array<Any> = arrayOf(
        if (enabled) 1 else 0,
        blurLevel,
        position.name,
        thirdMetric.name,
        if (showUsageRow) 1 else 0,
        mediaType.name,
        crop.scale,
        crop.offsetX,
        crop.offsetY,
        updatedAt,
    )

    companion object {
        private val BLUR_RADII_DP = intArrayOf(0, 4, 8, 14, 22)

        val MAX_BLUR_LEVEL = BLUR_RADII_DP.lastIndex

        /** Unknown or missing values fall back to the defaults. */
        fun fromRow(value: (column: String) -> String?): PanelConfig {
            val default = PanelConfig()
            return PanelConfig(
                enabled = value(ConfigContract.ENABLED).toFlag(default.enabled),
                blurLevel = (value(ConfigContract.BLUR_LEVEL)?.toIntOrNull() ?: default.blurLevel)
                    .coerceIn(BLUR_RADII_DP.indices),
                position = value(ConfigContract.POSITION).toEnum(default.position),
                thirdMetric = value(ConfigContract.THIRD_METRIC).toEnum(default.thirdMetric),
                showUsageRow = value(ConfigContract.SHOW_USAGE_ROW).toFlag(default.showUsageRow),
                mediaType = value(ConfigContract.MEDIA_TYPE).toEnum(default.mediaType),
                crop = MediaCrop.of(
                    value(ConfigContract.CROP_SCALE)?.toFloatOrNull(),
                    value(ConfigContract.CROP_OFFSET_X)?.toFloatOrNull(),
                    value(ConfigContract.CROP_OFFSET_Y)?.toFloatOrNull(),
                ),
                updatedAt = value(ConfigContract.UPDATED_AT)?.toLongOrNull() ?: default.updatedAt,
            )
        }

        private fun String?.toFlag(default: Boolean): Boolean = when (this) {
            "1" -> true
            "0" -> false
            else -> default
        }

        private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
            enumValues<T>().firstOrNull { it.name == this } ?: default
    }
}
