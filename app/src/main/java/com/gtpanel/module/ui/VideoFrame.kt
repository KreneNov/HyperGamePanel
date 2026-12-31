package com.gtpanel.module.ui

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import java.io.FileDescriptor
import java.io.IOException

internal object VideoFrame {
    private const val MAX_SIDE_PX = 1200

    /** First frame, upright and scaled down. The caller keeps ownership of [file]. */
    fun first(file: FileDescriptor): Bitmap = MediaMetadataRetriever().use { retriever ->
        retriever.setDataSource(file)
        val longSide = maxOf(
            retriever.number(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH),
            retriever.number(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT),
        )
        if (longSide <= 0) throw IOException("The file has no video track")
        val side = minOf(longSide, MAX_SIDE_PX)
        // Keeps the aspect ratio inside the given square.
        retriever.getScaledFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, side, side)
            ?: throw IOException("No video frame could be decoded")
    }

    private fun MediaMetadataRetriever.number(key: Int): Int = extractMetadata(key)?.toIntOrNull() ?: 0
}
