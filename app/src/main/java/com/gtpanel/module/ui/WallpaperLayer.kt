package com.gtpanel.module.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.FrameLayout

/**
 * Wallpaper, blur and scrim; without a wallpaper only the scrim, for the crop screen. The rounded
 * clip sits on this parent while the blur sits on the views inside [MediaView], so the corners stay
 * sharp at every blur level.
 */
@SuppressLint("ViewConstructor")
class WallpaperLayer(context: Context, wallpaper: Wallpaper?, blurRadiusDp: Int) : FrameLayout(context) {

    private val media = wallpaper?.let {
        MediaView(context, it) { view ->
            it.crop.placeIn(view.contentWidth, view.contentHeight, view.width.toFloat(), view.height.toFloat())
        }
    }

    var paused = false
        set(value) {
            field = value
            media?.paused = value
        }

    init {
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, view.context.dp(CORNER_RADIUS_DP))
            }
        }
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS

        media?.let(::addView)
        setBlur(blurRadiusDp)

        val scrim = View(context).apply {
            background = GradientDrawable().apply {
                orientation = GradientDrawable.Orientation.TOP_BOTTOM
                setColors(SCRIM_COLORS, SCRIM_STOPS)
            }
        }
        addView(scrim)
    }

    fun setBlur(radiusDp: Int) {
        media?.setBlur(radiusDp)
    }

    companion object {
        /** The stock background uses 10dp in both orientations; 15dp follows the frame drawn around the panel. */
        const val CORNER_RADIUS_DP = 15f

        /** Light tint behind the numbers, darkening towards the mode toggle. */
        private val SCRIM_COLORS = intArrayOf(
            Color.argb(0x40, 0, 0, 0),
            Color.argb(0x33, 0, 0, 0),
            Color.argb(0x99, 0, 0, 0),
        )
        private val SCRIM_STOPS = floatArrayOf(0f, 0.55f, 1f)
    }
}
