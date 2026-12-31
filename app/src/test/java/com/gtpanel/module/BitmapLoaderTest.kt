package com.gtpanel.module

import com.gtpanel.module.hook.BitmapLoader
import org.junit.Assert.assertEquals
import org.junit.Test

class BitmapLoaderTest {

    @Test
    fun `small images are not downsampled`() {
        assertEquals(1, BitmapLoader.sampleSize(1600, 1000, 1600))
    }

    @Test
    fun `large images are reduced below the limit in both orientations`() {
        assertEquals(2, BitmapLoader.sampleSize(3200, 1800, 1600))
        assertEquals(4, BitmapLoader.sampleSize(3000, 4000, 1600)) // 4000 / 2 is still above 1600
        assertEquals(8, BitmapLoader.sampleSize(12000, 9000, 1600))
    }

    @Test
    fun `fit keeps the aspect ratio and never enlarges`() {
        assertEquals(1200 to 675, BitmapLoader.fit(1920, 1080, 1200))
        assertEquals(675 to 1200, BitmapLoader.fit(1080, 1920, 1200))
        assertEquals(320 to 240, BitmapLoader.fit(320, 240, 1200))
        assertEquals(1200 to 1, BitmapLoader.fit(5000, 2, 1200))
    }
}
