package com.gtpanel.module

import com.gtpanel.module.config.MediaCrop
import com.gtpanel.module.ui.CropRect
import com.gtpanel.module.ui.CropTransform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CropTransformTest {

    private fun transform(width: Int, height: Int) = CropTransform(width, height).apply { setFrame(1000f, 500f) }

    @Test
    fun `starts centered with the largest possible crop`() {
        assertEquals(CropRect(0, 1250, 3000, 1500), transform(3000, 4000).crop())
        assertEquals(CropRect(1000, 0, 2000, 1000), transform(4000, 1000).crop())
    }

    @Test
    fun `dragging stops at the image edges`() {
        val transform = transform(3000, 4000)
        transform.pan(500f, 10_000f)
        assertEquals(CropRect(0, 0, 3000, 1500), transform.crop())
        transform.pan(-500f, -10_000f)
        assertEquals(CropRect(0, 2500, 3000, 1500), transform.crop())
    }

    @Test
    fun `zooming keeps the point under the fingers`() {
        val transform = transform(3000, 4000)
        transform.zoom(2f, 250f, 125f) // a quarter into the frame: image point 750, 1625
        assertEquals(CropRect(375, 1438, 1500, 750), transform.crop())
    }

    @Test
    fun `zoom is limited in both directions`() {
        val transform = transform(3000, 4000)
        transform.zoom(100f, 500f, 250f)
        assertEquals(500, transform.crop().width)
        transform.zoom(0.0001f, 0f, 0f)
        assertEquals(3000, transform.crop().width)
    }

    @Test
    fun `a new frame size keeps the visible area`() {
        val transform = transform(3000, 4000)
        transform.zoom(3f, 700f, 100f)
        val before = transform.crop()
        transform.setFrame(600f, 300f)
        assertEquals(before, transform.crop())
    }

    @Test
    fun `crop never leaves the image, even when it is smaller than the frame`() {
        for ((width, height) in listOf(1 to 1, 7 to 3, 333 to 777, 4096 to 2048)) {
            val transform = transform(width, height)
            transform.zoom(1.37f, 900f, 480f)
            transform.pan(-3333f, 777f)
            val crop = transform.crop()
            assertTrue("$width x $height: $crop", crop.left >= 0 && crop.top >= 0)
            assertTrue("$width x $height: $crop", crop.left + crop.width <= width && crop.top + crop.height <= height)
        }
    }

    @Test
    fun `normalized crop starts neutral`() {
        assertEquals(MediaCrop(1f, 0f, 0f), transform(3000, 4000).mediaCrop())
    }

    @Test
    fun `normalized crop puts the content where the user left it`() {
        for ((width, height) in listOf(1080 to 1920, 1920 to 1080, 480 to 480)) {
            val transform = transform(width, height)
            transform.zoom(2.3f, 200f, 400f)
            transform.pan(-140f, 90f)
            val rect = transform.mediaCrop().placeIn(width, height, 1000f, 500f)
            assertEquals(transform.offsetX, rect.left, 0.05f)
            assertEquals(transform.offsetY, rect.top, 0.05f)
            assertEquals(width * transform.scale, rect.right - rect.left, 0.05f)
            assertEquals(height * transform.scale, rect.bottom - rect.top, 0.05f)
        }
    }

    /** The crop starts with a scaled down first frame; the video then plays in its full size. */
    @Test
    fun `the drawn area depends on the frame, not on the size of the video`() {
        val transform = CropTransform(1200, 675).apply { setFrame(1000f, 500f) }

        val drawn = transform.placement(frameLeft = 60f, frameTop = 700f)

        assertEquals(60f, drawn.left, 0.01f)
        assertEquals(1060f, drawn.right, 0.01f)
        assertEquals(562.5f, drawn.bottom - drawn.top, 0.01f)
    }
}
