package com.gtpanel.module

import com.gtpanel.module.config.ContentRect
import com.gtpanel.module.config.MediaCrop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaCropTest {

    @Test
    fun `default crop covers the view and is centered`() {
        // 16:9 in a 2:1 panel: full width, 62.5 px too tall.
        assertRect(ContentRect(0f, -31.25f, 1000f, 531.25f), MediaCrop().placeIn(1920, 1080, 1000f, 500f))
        // Upright video: full width, only the middle is visible.
        assertRect(ContentRect(0f, -638.89f, 1000f, 1138.89f), MediaCrop().placeIn(1080, 1920, 1000f, 500f))
    }

    @Test
    fun `zoom multiplies the cover size around the focus point`() {
        assertRect(ContentRect(-500f, -250f, 1500f, 750f), MediaCrop(scale = 2f).placeIn(2000, 1000, 1000f, 500f))
    }

    @Test
    fun `offset moves the focus point to the middle of the view`() {
        // The point at 60% / 45% of the content has to end up at 500, 250.
        val rect = MediaCrop(3f, 0.1f, -0.05f).placeIn(2000, 1000, 1000f, 500f)
        assertEquals(500f, rect.left + 0.6f * (rect.right - rect.left), 0.01f)
        assertEquals(250f, rect.top + 0.45f * (rect.bottom - rect.top), 0.01f)
    }

    @Test
    fun `every panel shape shows the same focus point and stays covered`() {
        val crop = MediaCrop(2.5f, 0.12f, -0.2f)
        for ((width, height) in listOf(812f to 406f, 1000f to 500f, 798f to 516f)) {
            val rect = crop.placeIn(1080, 1920, width, height)
            assertEquals(width / 2, rect.left + 0.62f * (rect.right - rect.left), 0.05f)
            assertEquals(height / 2, rect.top + 0.3f * (rect.bottom - rect.top), 0.05f)
            assertTrue("$width x $height: $rect", rect.left <= 0f && rect.top <= 0f && rect.right >= width && rect.bottom >= height)
        }
    }

    @Test
    fun `focus at the edge is pulled back so no gap appears`() {
        assertRect(ContentRect(0f, -62.5f, 1000f, 500f), MediaCrop(1f, 0.5f, 0.5f).placeIn(1920, 1080, 1000f, 500f))
        assertRect(ContentRect(0f, 0f, 1000f, 562.5f), MediaCrop(1f, -0.5f, -0.5f).placeIn(1920, 1080, 1000f, 500f))
    }

    @Test
    fun `values out of range are limited and broken ones ignored`() {
        assertEquals(MediaCrop(6f, 0.5f, -0.5f), MediaCrop.of(99f, 3f, -3f))
        assertEquals(MediaCrop(1f, 0f, 0f), MediaCrop.of(0.2f, null, Float.NaN))
        assertEquals(MediaCrop(1f, 0f, 0f), MediaCrop.of(Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, null))
    }

    @Test
    fun `text form survives a round trip`() {
        val crop = MediaCrop(1.75f, -0.123456f, 0.4f)
        assertEquals(crop, MediaCrop.decode(crop.encode()))
        assertEquals(MediaCrop(), MediaCrop.decode(null))
        assertEquals(MediaCrop(), MediaCrop.decode("2,abc"))
    }

    private fun assertRect(expected: ContentRect, actual: ContentRect) {
        assertEquals("left of $actual", expected.left, actual.left, 0.01f)
        assertEquals("top of $actual", expected.top, actual.top, 0.01f)
        assertEquals("right of $actual", expected.right, actual.right, 0.01f)
        assertEquals("bottom of $actual", expected.bottom, actual.bottom, 0.01f)
    }
}
