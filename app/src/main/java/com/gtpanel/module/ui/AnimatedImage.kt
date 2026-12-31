package com.gtpanel.module.ui

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.widget.ImageView
import com.gtpanel.module.hook.BitmapLoader
import java.nio.ByteBuffer

/** Plays a GIF or animated WebP in the [view] that already shows its first frame. */
internal class AnimatedImage(
    private val view: ImageView,
    private val wallpaper: Wallpaper,
    /** The new drawable may have another size than the still picture. */
    private val onDrawableChanged: () -> Unit,
) : MovingMedia {

    private val load = BackgroundLoad<Drawable>()
    private var drawable: AnimatedImageDrawable? = null
    private var playing = false
    private var failed = false

    override fun setPlaying(playing: Boolean) = guarded("play/pause") {
        this.playing = playing
        val drawable = drawable
        when {
            drawable == null -> if (playing) open()
            playing -> drawable.start()
            else -> drawable.stop()
        }
    }

    private fun open() {
        if (failed || load.isRunning) return
        load.start(::decode) { result ->
            result.onSuccess { guarded("show") { show(it) } }.onFailure { fail("decode", it) }
        }
    }

    /** Decodes from memory, so no file stays open while the animation runs. */
    private fun decode(): Drawable =
        ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(wallpaper.readBytes()))) { decoder, info, _ ->
            val (width, height) = BitmapLoader.fit(info.size.width, info.size.height, MAX_SIDE_PX)
            decoder.setTargetSize(width, height)
        }

    private fun show(loaded: Drawable) {
        val animated = loaded as? AnimatedImageDrawable ?: throw IllegalStateException("Not animated: $loaded")
        animated.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
        drawable = animated
        view.setImageDrawable(animated)
        onDrawableChanged()
        if (playing) animated.start()
    }

    override fun release() {
        load.cancel()
        val drawable = drawable ?: return
        this.drawable = null
        drawable.stop()
        view.setImageBitmap(wallpaper.still)
        onDrawableChanged()
    }

    private inline fun guarded(step: String, block: () -> Unit) = try {
        block()
    } catch (t: Throwable) {
        fail(step, t)
    }

    /** Leaves the still picture in place. */
    private fun fail(step: String, error: Throwable) {
        failed = true
        release()
        wallpaper.onError("Animated wallpaper: $step failed, showing its first frame", error)
    }

    private companion object {
        const val MAX_SIDE_PX = 1200
    }
}
