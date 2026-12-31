package com.gtpanel.module

import com.gtpanel.module.config.ConfigContract
import com.gtpanel.module.config.DashboardPosition
import com.gtpanel.module.config.MediaCrop
import com.gtpanel.module.config.MediaType
import com.gtpanel.module.config.PanelConfig
import com.gtpanel.module.config.ThirdMetric
import org.junit.Assert.assertEquals
import org.junit.Test

class PanelConfigTest {

    private fun parse(vararg values: Pair<String, String?>) = PanelConfig.fromRow(mapOf(*values)::get)

    @Test
    fun `row survives a round trip`() {
        val config = PanelConfig(
            enabled = false,
            blurLevel = 4,
            position = DashboardPosition.BOTTOM,
            thirdMetric = ThirdMetric.MEMORY,
            showUsageRow = true,
            mediaType = MediaType.VIDEO,
            crop = MediaCrop(2.25f, -0.125f, 0.3f),
            updatedAt = 1_798_700_000_000,
        )
        val row = ConfigContract.COLUMNS.zip(config.toRow().map { it.toString() }).toMap()
        assertEquals(config, PanelConfig.fromRow(row::get))
    }

    @Test
    fun `missing or unknown values use defaults`() {
        assertEquals(PanelConfig(), parse())
        assertEquals(
            PanelConfig(),
            parse(
                ConfigContract.ENABLED to "maybe",
                ConfigContract.BLUR_LEVEL to "x",
                ConfigContract.POSITION to "LEFT",
                ConfigContract.THIRD_METRIC to null,
                ConfigContract.MEDIA_TYPE to "AUDIO",
                ConfigContract.CROP_SCALE to "NaN",
                ConfigContract.CROP_OFFSET_X to "left",
            ),
        )
    }

    @Test
    fun `blur level is clamped to 0-4`() {
        assertEquals(0, parse(ConfigContract.BLUR_LEVEL to "-3").blurLevel)
        assertEquals(4, parse(ConfigContract.BLUR_LEVEL to "99").blurLevel)
    }

    @Test
    fun `crop values are limited to what the crop screen can produce`() {
        val config = parse(
            ConfigContract.CROP_SCALE to "50",
            ConfigContract.CROP_OFFSET_X to "-7",
            ConfigContract.CROP_OFFSET_Y to "0.25",
        )
        assertEquals(MediaCrop(6f, -0.5f, 0.25f), config.crop)
    }

    @Test
    fun `updatedAt always increases`() {
        val config = PanelConfig(updatedAt = 1000)
        assertEquals(5000, config.touched(now = 5000).updatedAt)
        assertEquals(1001, config.touched(now = 1000).updatedAt)
        assertEquals(1001, config.touched(now = 10).updatedAt) // clock set back
    }

    @Test
    fun `blur radius grows from zero`() {
        assertEquals(listOf(0, 4, 8, 14, 22), (0..4).map { PanelConfig(blurLevel = it).blurRadiusDp })
    }
}
