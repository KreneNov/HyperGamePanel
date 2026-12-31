package com.gtpanel.module.hook

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.IOException

internal object BitmapLoader {
    /** The panel is about 810 px wide on this device, so this leaves headroom without wasting memory. */
    private const val MAX_SIDE_PX = 1600

    /** First frame, if the image is animated. */
    fun decode(bytes: ByteArray, maxSide: Int = MAX_SIDE_PX): Bitmap {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        if (options.outWidth <= 0 || options.outHeight <= 0) {
            throw IOException("Wallpaper is not a readable image (${bytes.size} bytes)")
        }
        options.inJustDecodeBounds = false
        options.inSampleSize = sampleSize(options.outWidth, options.outHeight, maxSide)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?: throw IOException("Cannot decode ${options.outWidth}x${options.outHeight} wallpaper")
    }

    /** Smallest power of two that brings the longer side down to [maxSide]. */
    fun sampleSize(width: Int, height: Int, maxSide: Int): Int {
        var sample = 1
        while (maxOf(width, height) / sample > maxSide) sample *= 2
        return sample
    }

    /** Size with the same aspect ratio whose longer side is at most [maxSide]. */
    fun fit(width: Int, height: Int, maxSide: Int): Pair<Int, Int> {
        val factor = minOf(1f, maxSide.toFloat() / maxOf(width, height))
        return maxOf(1, Math.round(width * factor)) to maxOf(1, Math.round(height * factor))
    }
}
