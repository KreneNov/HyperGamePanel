package com.gtpanel.module.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.widget.FrameLayout
import com.gtpanel.module.config.ContentRect
import com.gtpanel.module.config.MediaCrop
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Drag with one finger, pinch with two; animations and videos keep playing. Everything outside the
 * frame is dimmed.
 */
class CropView(context: Context, attrs: AttributeSet?) : FrameLayout(context, attrs) {

    private var media: MediaView? = null
    private var transform: CropTransform? = null
    private var aspectRatio = 0f

    private val frame = RectF()
    private var frameRadius = 0f

    private val dimPath = Path().apply { fillType = Path.FillType.EVEN_ODD }
    private val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(0xB3, 0, 0, 0) }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = context.dp(1.5f)
        color = Color.WHITE
    }

    private var lastX = 0f
    private var lastY = 0f
    private var lastSpan = 0f

    var paused = false
        set(value) {
            field = value
            media?.paused = value
        }

    fun setWallpaper(wallpaper: Wallpaper) {
        removeAllViews()
        media = MediaView(context, wallpaper, ::placement).also {
            it.paused = paused
            addView(it)
        }
    }

    /** The frame belongs to the overlay shown on top, so both always line up. */
    fun setFrame(left: Int, top: Int, right: Int, bottom: Int, radius: Float) {
        frame.set(left.toFloat(), top.toFloat(), right.toFloat(), bottom.toFloat())
        frameRadius = radius
        updateDim()
        media?.updatePlacement()
        invalidate()
    }

    /** For an image that is cut now. */
    fun crop(): CropRect? = transform?.crop()

    /** For media that is stored whole and cut while it is drawn. */
    fun mediaCrop(): MediaCrop? = transform?.mediaCrop()

    private fun placement(media: MediaView): ContentRect? {
        if (frame.isEmpty) return null
        val transform = transformFor(media.contentWidth, media.contentHeight)
        transform.setFrame(frame.width(), frame.height())
        return transform.placement(frame.left, frame.top)
    }

    /**
     * A video reports its exact size late. Its first frame is often smaller but has the same shape,
     * apart from rounding, so the position chosen so far stays valid.
     */
    private fun transformFor(width: Int, height: Int): CropTransform {
        val ratio = width.toFloat() / height
        transform?.let { if (abs(ratio / aspectRatio - 1) < 0.01f) return it }
        aspectRatio = ratio
        return CropTransform(width, height).also { transform = it }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateDim()
    }

    private fun updateDim() {
        dimPath.rewind()
        dimPath.addRect(0f, 0f, width.toFloat(), height.toFloat(), Path.Direction.CW)
        dimPath.addRoundRect(frame, frameRadius, frameRadius, Path.Direction.CW)
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (media == null) return
        canvas.drawPath(dimPath, dimPaint)
        canvas.drawRoundRect(frame, frameRadius, frameRadius, borderPaint)
    }

    @SuppressLint("ClickableViewAccessibility") // Dragging has no click equivalent.
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val transform = transform ?: return false
        // A finger that is going up is still listed in the event, but must not count any more.
        val leaving = if (event.actionMasked == MotionEvent.ACTION_POINTER_UP) event.actionIndex else -1
        val pointers = (0 until event.pointerCount).filter { it != leaving }
        val x = pointers.map(event::getX).average().toFloat()
        val y = pointers.map(event::getY).average().toFloat()
        val span = pointers.map { hypot(event.getX(it) - x, event.getY(it) - y) }.average().toFloat()

        if (event.actionMasked == MotionEvent.ACTION_MOVE) {
            transform.pan(x - lastX, y - lastY)
            if (pointers.size > 1 && lastSpan > 0f) {
                transform.zoom(span / lastSpan, x - frame.left, y - frame.top)
            }
            media?.updatePlacement()
        }
        // On any other action the set of fingers changed: restart from here so the image does not jump.
        lastX = x
        lastY = y
        lastSpan = span
        return true
    }
}
