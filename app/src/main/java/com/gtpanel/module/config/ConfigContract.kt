package com.gtpanel.module.config

object ConfigContract {
    const val AUTHORITY = "io.github.krenenov.hypergamepanel.panel"
    const val PATH_CONFIG = "config"
    const val PATH_WALLPAPER = "wallpaper"

    const val ENABLED = "enabled"
    const val BLUR_LEVEL = "blur_level"
    const val POSITION = "position"
    const val THIRD_METRIC = "third_metric"
    const val SHOW_USAGE_ROW = "show_usage_row"
    const val MEDIA_TYPE = "media_type"
    const val CROP_SCALE = "crop_scale"
    const val CROP_OFFSET_X = "crop_offset_x"
    const val CROP_OFFSET_Y = "crop_offset_y"
    const val UPDATED_AT = "updated_at"

    val COLUMNS = arrayOf(
        ENABLED,
        BLUR_LEVEL,
        POSITION,
        THIRD_METRIC,
        SHOW_USAGE_ROW,
        MEDIA_TYPE,
        CROP_SCALE,
        CROP_OFFSET_X,
        CROP_OFFSET_Y,
        UPDATED_AT,
    )
}
