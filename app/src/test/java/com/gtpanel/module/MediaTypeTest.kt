package com.gtpanel.module

import com.gtpanel.module.config.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class MediaTypeTest {

    @Test
    fun `webp and gif are told apart by their frames, not by their mime type`() {
        assertEquals(MediaType.IMAGE, MediaType.classify("image/webp") { false })
        assertEquals(MediaType.GIF, MediaType.classify("image/webp") { true })
        assertEquals(MediaType.IMAGE, MediaType.classify("image/gif") { false })
        assertEquals(MediaType.GIF, MediaType.classify("image/gif") { true })
        assertEquals(MediaType.IMAGE, MediaType.classify("image/jpeg") { false })
    }

    @Test
    fun `videos are recognized without decoding them as an image`() {
        val decode = { fail("must not be decoded"); false }
        assertEquals(MediaType.VIDEO, MediaType.classify("video/mp4", decode))
        assertEquals(MediaType.VIDEO, MediaType.classify("VIDEO/quicktime", decode))
    }

    @Test
    fun `unknown mime type falls back to what the decoder says`() {
        assertEquals(MediaType.IMAGE, MediaType.classify(null) { false })
        assertEquals(MediaType.GIF, MediaType.classify(null) { true })
    }

    @Test
    fun `type of a saved file follows its extension`() {
        for (type in MediaType.entries) assertEquals(type, MediaType.ofFile("1798700000000${type.extension}"))
        assertEquals(MediaType.IMAGE, MediaType.ofFile("1798700000000.jpg")) // Saved by 0.2.0.
        assertNull(MediaType.ofFile("1798700000000.mp4.tmp"))
    }
}
