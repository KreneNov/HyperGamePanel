package com.gtpanel.module.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import com.gtpanel.module.config.DashboardPosition

/** Small 2:1 diagram of the panel: three columns at one of the presets, above the mode toggle. */
class LayoutPresetView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    var position = DashboardPosition.CENTER
        set(value) {
            field = value
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(width, width / 2)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val inset = w * 0.08f
        val columnHeight = h * 0.2f
        val toggleTop = h * 0.73f

        paint.color = Color.rgb(0x3A, 0x3A, 0x3A)
        canvas.drawRoundRect(0f, 0f, w, h, h * 0.11f, h * 0.11f, paint)
        paint.color = Color.rgb(0x5C, 0x5C, 0x5C)
        canvas.drawRoundRect(inset, toggleTop, w - inset, h * 0.9f, h * 0.06f, h * 0.06f, paint)

        val areaTop = h * 0.1f
        val areaBottom = toggleTop - h * 0.07f
        val top = when (position) {
            DashboardPosition.TOP -> areaTop
            DashboardPosition.CENTER -> (areaTop + areaBottom - columnHeight) / 2
            DashboardPosition.BOTTOM -> areaBottom - columnHeight
        }
        val gap = w * 0.08f
        val columnWidth = (w - 2 * inset - 2 * gap) / 3
        paint.color = Color.WHITE
        repeat(3) {
            val left = inset + it * (columnWidth + gap)
            canvas.drawRoundRect(left, top, left + columnWidth, top + columnHeight, h * 0.04f, h * 0.04f, paint)
        }
    }
}
