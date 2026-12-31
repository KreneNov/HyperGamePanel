package com.gtpanel.module.config

data class ContentRect(val left: Float, val top: Float, val right: Float, val bottom: Float)

/**
 * Which part of a picture or video is shown, independent of the size and shape of the view.
 *
 * [scale] multiplies the smallest size that covers the view. [offsetX] and [offsetY] are the distance
 * from the middle of the content to the point shown in the middle of the view, as a fraction of the
 * content size.
 */
data class MediaCrop(val scale: Float = 1f, val offsetX: Float = 0f, val offsetY: Float = 0f) {

    /** Where the whole content has to be drawn so that this part fills the view without gaps. */
    fun placeIn(contentWidth: Int, contentHeight: Int, viewWidth: Float, viewHeight: Float): ContentRect {
        val total = maxOf(viewWidth / contentWidth, viewHeight / contentHeight) * scale
        val width = contentWidth * total
        val height = contentHeight * total
        val left = (viewWidth / 2 - (0.5f + offsetX) * width).coerceIn(minOf(0f, viewWidth - width), 0f)
        val top = (viewHeight / 2 - (0.5f + offsetY) * height).coerceIn(minOf(0f, viewHeight - height), 0f)
        return ContentRect(left, top, left + width, top + height)
    }

    fun encode(): String = "$scale,$offsetX,$offsetY"

    companion object {
        const val MAX_SCALE = 6f

        /** Limits the values to what the crop screen can produce; missing or broken ones are neutral. */
        fun of(scale: Float?, offsetX: Float?, offsetY: Float?) = MediaCrop(
            scale = scale.finiteOr(1f).coerceIn(1f, MAX_SCALE),
            offsetX = offsetX.finiteOr(0f).coerceIn(-0.5f, 0.5f),
            offsetY = offsetY.finiteOr(0f).coerceIn(-0.5f, 0.5f),
        )

        fun decode(text: String?): MediaCrop {
            val values = text?.split(',')?.map { it.toFloatOrNull() }
            if (values == null || values.size != 3 || null in values) return MediaCrop()
            return of(values[0], values[1], values[2])
        }

        private fun Float?.finiteOr(default: Float): Float = if (this != null && isFinite()) this else default
    }
}
