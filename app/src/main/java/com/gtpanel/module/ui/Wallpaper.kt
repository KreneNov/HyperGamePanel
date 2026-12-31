package com.gtpanel.module.ui

import android.graphics.Bitmap
import android.os.ParcelFileDescriptor
import com.gtpanel.module.config.MediaCrop
import com.gtpanel.module.config.MediaType
import com.gtpanel.module.hook.BitmapLoader
import java.io.DataInputStream
import java.io.IOException

/**
 * What a [MediaView] shows. Only the [still] is kept in memory; a moving wallpaper opens its file
 * again for every view, so nothing heavy outlives the panel.
 */
class Wallpaper(
    val type: MediaType,
    /** The picture itself, or the first frame: shown until the media runs, and for good if it cannot. */
    val still: Bitmap,
    val crop: MediaCrop,
    /** Called on a worker thread. The receiver closes the descriptor. */
    val open: () -> ParcelFileDescriptor,
    /** Playback problems, reported on the main thread. */
    val onError: (message: String, error: Throwable?) -> Unit,
) {
    fun readBytes(): ByteArray = readBytes(open)

    companion object {
        private const val MAX_FILE_BYTES = 32L * 1024 * 1024

        /** Blocking. Throws if not even a still picture can be read. */
        fun load(
            type: MediaType,
            crop: MediaCrop,
            onError: (message: String, error: Throwable?) -> Unit,
            open: () -> ParcelFileDescriptor,
        ): Wallpaper {
            val still = when (type) {
                MediaType.VIDEO -> open().use { VideoFrame.first(it.fileDescriptor) }
                else -> BitmapLoader.decode(readBytes(open))
            }
            return Wallpaper(type, still, crop, open, onError)
        }

        /** Reads the bytes ourselves: decodeFileDescriptor would hide an SELinux EACCES behind a null. */
        private fun readBytes(open: () -> ParcelFileDescriptor): ByteArray =
            ParcelFileDescriptor.AutoCloseInputStream(open()).use {
                val size = it.channel.size()
                if (size > MAX_FILE_BYTES) throw IOException("Wallpaper file is too large ($size bytes)")
                // One array of the exact size: readBytes() would need twice the memory for a moment.
                ByteArray(size.toInt()).also(DataInputStream(it)::readFully)
            }
    }
}
