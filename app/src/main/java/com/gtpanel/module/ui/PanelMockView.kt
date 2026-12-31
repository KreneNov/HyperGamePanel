package com.gtpanel.module.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.gtpanel.module.config.PanelConfig
import com.gtpanel.module.config.ThirdMetric

/**
 * Copy of the landscape panel, built from the same views the hook uses. It is laid out at the real
 * size (812x406 px at 480 dpi) and then scaled, so text, blur and corners keep their proportions.
 */
class PanelMockView(context: Context, attrs: AttributeSet?) : FrameLayout(context, attrs) {

    private val stage = FrameLayout(context)
    private val stageWidth = context.dpInt(812 * PX)
    private val stageHeight = context.dpInt(406 * PX)

    private var layer: WallpaperLayer? = null
    private var shown: Wallpaper? = null

    /** Stops an animation or video while the screen is in the background. */
    var paused = false
        set(value) {
            field = value
            layer?.paused = value
        }

    val cornerRadius: Float
        get() = context.dp(WallpaperLayer.CORNER_RADIUS_DP) * width / stageWidth

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        stage.pivotX = 0f
        stage.pivotY = 0f
        addView(stage)
    }

    /** Without a [wallpaper] only the scrim and the panel content are drawn. */
    fun show(config: PanelConfig, wallpaper: Wallpaper?) {
        showLayer(config.blurRadiusDp, wallpaper)
        stage.removeViews(1, stage.childCount - 1)

        val area = PanelGeometry.dashboardArea(
            contentTop = 0,
            contentPaddingTop = context.dpInt(CONTENT_TOP),
            usageRowTop = context.dpInt(USAGE_TOP),
            toggleTop = context.dpInt(TOGGLE_TOP),
            showUsageRow = config.showUsageRow,
            gap = context.dpInt(PanelGeometry.GAP_DP),
        )
        val cpu = config.thirdMetric == ThirdMetric.CPU
        val dashboard = DashboardView(context, config.position, if (cpu) "CPU" else "Memory").apply {
            setBattery(82)
            setFps(60)
            setThird(if (cpu) SAMPLE_CPU else SAMPLE_MEMORY)
        }
        stage.addView(dashboard, LayoutParams(LayoutParams.MATCH_PARENT, area.bottom - area.top).apply { topMargin = area.top })

        if (config.showUsageRow) {
            stage.addView(usageBar("CPU", SAMPLE_CPU), usageParams(Gravity.START))
            stage.addView(usageBar("Memory", SAMPLE_MEMORY), usageParams(Gravity.END))
        }
        stage.addView(modeToggle(), sideMargins(LayoutParams.MATCH_PARENT, context.dpInt(TOGGLE_HEIGHT), TOGGLE_TOP))
    }

    /** Keeps the layer while only settings change, so a video does not start over with every edit. */
    private fun showLayer(blurRadiusDp: Int, wallpaper: Wallpaper?) {
        val current = layer
        if (current != null && wallpaper === shown) {
            current.setBlur(blurRadiusDp)
            return
        }
        current?.let(stage::removeView)
        shown = wallpaper
        layer = WallpaperLayer(context, wallpaper, blurRadiusDp).also {
            it.paused = paused
            stage.addView(it, 0)
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        stage.measure(
            MeasureSpec.makeMeasureSpec(stageWidth, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(stageHeight, MeasureSpec.EXACTLY),
        )
        setMeasuredDimension(width, width / 2)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        stage.layout(0, 0, stageWidth, stageHeight)
        stage.scaleX = (right - left) / stageWidth.toFloat()
        stage.scaleY = (bottom - top) / stageHeight.toFloat()
    }

    private fun usageBar(label: String, percent: Int) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(text("$label  $percent%", 10f))
        val track = LinearLayout(context).apply {
            background = rounded(Color.argb(0x33, 255, 255, 255), 3f)
            addView(View(context).apply { background = rounded(Color.WHITE, 3f) }, weighted(percent))
            addView(View(context), weighted(100 - percent))
        }
        val params = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, context.dpInt(6f))
        params.topMargin = context.dpInt(4f)
        addView(track, params)
    }

    private fun usageParams(side: Int) =
        sideMargins(context.dpInt(254 * PX), LayoutParams.WRAP_CONTENT, USAGE_TOP).apply { gravity = side }

    private fun modeToggle() = LinearLayout(context).apply {
        background = rounded(Color.argb(0x33, 255, 255, 255), 8f)
        val selected = text("Balanced", 11f).apply { background = rounded(Color.argb(0x4D, 255, 255, 255), 8f) }
        addView(selected, weighted(1))
        addView(text("Wild Boost", 11f), weighted(1))
    }

    private fun sideMargins(width: Int, height: Int, top: Float) = LayoutParams(width, height).apply {
        topMargin = context.dpInt(top)
        marginStart = context.dpInt(CONTENT_SIDE)
        marginEnd = context.dpInt(CONTENT_SIDE)
    }

    private fun weighted(weight: Int) =
        LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight.toFloat())

    private fun text(value: String, sizeDp: Float) = TextView(context).apply {
        text = value
        gravity = Gravity.CENTER
        includeFontPadding = false
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_DIP, sizeDp)
    }

    private fun rounded(color: Int, radiusDp: Float) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = context.dp(radiusDp)
    }

    /** Positions in dp, from the landscape UI dump (HOOK_MAP.md, sections 4 and 6). */
    private companion object {
        const val PX = 1 / 3f
        const val CONTENT_TOP = 7f
        const val CONTENT_SIDE = 8f
        const val USAGE_TOP = 199 * PX
        const val TOGGLE_TOP = 296 * PX
        const val TOGGLE_HEIGHT = 86 * PX

        const val SAMPLE_CPU = 39
        const val SAMPLE_MEMORY = 55
    }
}
