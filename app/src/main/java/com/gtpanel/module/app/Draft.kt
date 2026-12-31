package com.gtpanel.module.app

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.annotation.StringRes
import com.gtpanel.module.R
import com.gtpanel.module.config.MediaType
import com.gtpanel.module.ui.VideoFrame
import java.io.File
import java.io.IOException

/** A failure the user can do something about. */
internal class ImportException(@StringRes val userMessage: Int, message: String) : IOException(message)

/** A picked file, ready to be adjusted. [file] holds what will be saved, except for images. */
internal class Draft(val type: MediaType, val still: Bitmap, private val file: File) {

    fun open(): ParcelFileDescriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)

    companion object {
        private const val MAX_ANIMATION_BYTES = 20L * 1024 * 1024

        /** Blocking. On failure [file] may be left behind half written. */
        fun create(context: Context, uri: Uri, file: File): Draft {
            val picture by lazy { CropImage.load(context.contentResolver, uri) }
            return when (val type = MediaType.classify(context.contentResolver.getType(uri)) { picture.isAnimated }) {
                MediaType.IMAGE -> Draft(type, picture.bitmap, file)
                MediaType.GIF -> {
                    copyAnimation(context, uri, file)
                    Draft(type, picture.bitmap, file)
                }
                MediaType.VIDEO -> {
                    VideoTrack.copy(context, uri, file)
                    Draft(type, firstFrame(file), file)
                }
            }
        }

        private fun copyAnimation(context: Context, uri: Uri, file: File) {
            val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open $uri")
            input.use {
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_ANIMATION_BYTES) {
                            throw ImportException(R.string.error_animation_too_large, "Animation is over $MAX_ANIMATION_BYTES bytes")
                        }
                        output.write(buffer, 0, count)
                    }
                }
            }
        }

        private fun firstFrame(file: File): Bitmap =
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { VideoFrame.first(it.fileDescriptor) }
    }
}
