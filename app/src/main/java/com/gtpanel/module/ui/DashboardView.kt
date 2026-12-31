package com.gtpanel.module.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.gtpanel.module.config.DashboardPosition

/** Three equal columns, placed inside the area this view is laid out to by [DashboardPosition]. */
@SuppressLint("ViewConstructor")
class DashboardView(
    context: Context,
    position: DashboardPosition,
    thirdLabel: String,
) : FrameLayout(context) {

    private val battery = Column(context, "Battery", "%")
    private val fps = Column(context, "Frame rate", " FPS")
    private val third = Column(context, thirdLabel, "%")

    init {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addColumn(battery)
            addDivider()
            addColumn(fps)
            addDivider()
            addColumn(third)
        }
        val gravity = when (position) {
            DashboardPosition.TOP -> Gravity.TOP
            DashboardPosition.CENTER -> Gravity.CENTER_VERTICAL
            DashboardPosition.BOTTOM -> Gravity.BOTTOM
        }
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, gravity))
    }

    fun setBattery(percent: Int?) = battery.show(percent)

    fun setFps(value: Int?) = fps.show(value)

    fun setThird(percent: Int?) = third.show(percent)

    private fun LinearLayout.addColumn(column: Column) =
        addView(column, LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

    private fun LinearLayout.addDivider() {
        val divider = View(context).apply { setBackgroundColor(Color.argb(0x4D, 255, 255, 255)) }
        addView(divider, LinearLayout.LayoutParams(context.dpInt(1f), context.dpInt(22f)))
    }

    private class Column(context: Context, label: String, private val unit: String) : LinearLayout(context) {

        private val valueView = text(context, 22f, Color.WHITE).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }

        init {
            orientation = VERTICAL
            // MATCH_PARENT width keeps setText from requesting a layout on every sample.
            addView(valueView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            val labelView = text(context, 9f, Color.argb(0xD9, 255, 255, 255)).apply { text = label }
            addView(labelView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            show(null)
        }

        fun show(raw: Int?) {
            val value = MetricFormat.value(raw)
            valueView.text = if (value == MetricFormat.UNKNOWN) {
                value
            } else {
                SpannableString(value + unit).apply {
                    setSpan(RelativeSizeSpan(0.5f), value.length, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
        }

        /** Sizes are in dp like the stock panel, whose height does not follow the font scale. */
        private fun text(context: Context, sizeDp: Float, color: Int) = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, sizeDp)
            setTextColor(color)
            gravity = Gravity.CENTER
            maxLines = 1
            includeFontPadding = false
            setShadowLayer(context.dp(2f), 0f, context.dp(0.5f), Color.argb(0x99, 0, 0, 0))
        }
    }
}
