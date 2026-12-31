package com.gtpanel.module.ui

import com.gtpanel.module.config.ContentRect
import com.gtpanel.module.config.MediaCrop

data class CropRect(val left: Int, val top: Int, val width: Int, val height: Int)

/**
 * Position of an image under a fixed crop frame, in frame coordinates. The image always covers the
 * whole frame, so every crop is a full picture.
 */
class CropTransform(private val imageWidth: Int, private val imageHeight: Int) {

    var scale = 1f
        private set
    var offsetX = 0f
        private set
    var offsetY = 0f
        private set

    private var frameWidth = 0f
    private var frameHeight = 0f
    private var minScale = 1f

    /** The first call centers the image at its smallest size; later ones keep the visible area. */
    fun setFrame(width: Float, height: Float) {
        if (width <= 0f || height <= 0f || (width == frameWidth && height == frameHeight)) return
        val first = frameWidth == 0f
        val zoom = scale / minScale
        val centerX = if (first) imageWidth / 2f else (frameWidth / 2 - offsetX) / scale
        val centerY = if (first) imageHeight / 2f else (frameHeight / 2 - offsetY) / scale
        frameWidth = width
        frameHeight = height
        minScale = maxOf(width / imageWidth, height / imageHeight)
        scale = if (first) minScale else minScale * zoom
        offsetX = width / 2 - centerX * scale
        offsetY = height / 2 - centerY * scale
        clampOffset()
    }

    fun pan(dx: Float, dy: Float) {
        offsetX += dx
        offsetY += dy
        clampOffset()
    }

    /** Zooms around a point that stays in place, unless an image edge would enter the frame. */
    fun zoom(factor: Float, focusX: Float, focusY: Float) {
        val next = (scale * factor).coerceIn(minScale, minScale * MediaCrop.MAX_SCALE)
        val applied = next / scale
        offsetX = focusX - (focusX - offsetX) * applied
        offsetY = focusY - (focusY - offsetY) * applied
        scale = next
        clampOffset()
    }

    /**
     * Where to draw the whole image. [scale] only fits the size given to this class, so a video that
     * turns out larger than its first frame must be drawn into this same area.
     */
    fun placement(frameLeft: Float, frameTop: Float): ContentRect {
        val left = frameLeft + offsetX
        val top = frameTop + offsetY
        return ContentRect(left, top, left + imageWidth * scale, top + imageHeight * scale)
    }

    /** Part of the image inside the frame, in image pixels. */
    fun crop(): CropRect {
        val left = Math.round(-offsetX / scale).coerceIn(0, imageWidth - 1)
        val top = Math.round(-offsetY / scale).coerceIn(0, imageHeight - 1)
        return CropRect(
            left = left,
            top = top,
            width = Math.round(frameWidth / scale).coerceIn(1, imageWidth - left),
            height = Math.round(frameHeight / scale).coerceIn(1, imageHeight - top),
        )
    }

    /** The same area in a form that fits any view. */
    fun mediaCrop(): MediaCrop = MediaCrop.of(
        scale = scale / minScale,
        offsetX = (frameWidth / 2 - offsetX) / scale / imageWidth - 0.5f,
        offsetY = (frameHeight / 2 - offsetY) / scale / imageHeight - 0.5f,
    )

    private fun clampOffset() {
        // minOf guards against a tiny positive bound caused by float rounding at the minimum scale.
        offsetX = offsetX.coerceIn(minOf(0f, frameWidth - imageWidth * scale), 0f)
        offsetY = offsetY.coerceIn(minOf(0f, frameHeight - imageHeight * scale), 0f)
    }
}
