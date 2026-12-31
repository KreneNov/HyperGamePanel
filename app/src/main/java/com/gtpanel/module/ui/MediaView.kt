package com.gtpanel.module.ui

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.PowerManager
import android.view.TextureView
import android.view.View
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import android.widget.ImageView
import com.gtpanel.module.config.ContentRect
import com.gtpanel.module.config.MediaType
import com.gtpanel.module.ui.PlaybackGate.Blocker

/**
 * Draws a [Wallpaper] where [placement] puts it, and plays it only while it can really be seen.
 * Decoders are released when the view leaves its window or the window itself is hidden.
 */
@SuppressLint("ViewConstructor")
class MediaView(
    context: Context,
    private val wallpaper: Wallpaper,
    /** Rectangle for the whole content in view coordinates. Asked again whenever a size changes. */
    private val placement: (MediaView) -> ContentRect?,
) : FrameLayout(context) {

    /** Only the ratio of the two matters. */
    var contentWidth = wallpaper.still.width
        private set
    var contentHeight = wallpaper.still.height
        private set

    /** Set by the owner, for example while its screen is in the background. */
    var paused = false
        set(value) {
            field = value
            gate.set(Blocker.OWNER, value)
        }

    private val image = ImageView(context).apply {
        scaleType = ImageView.ScaleType.MATRIX
        setImageBitmap(wallpaper.still)
    }
    private val texture = if (wallpaper.type == MediaType.VIDEO) TextureView(context) else null
    private val media: MovingMedia? = when (wallpaper.type) {
        MediaType.IMAGE -> null
        MediaType.GIF -> AnimatedImage(image, wallpaper, ::updatePlacement)
        MediaType.VIDEO -> LoopingVideo(
            texture!!,
            wallpaper,
            onSize = ::onVideoSize,
            onShown = { image.visibility = if (it) INVISIBLE else VISIBLE },
        )
    }
    private val gate = PlaybackGate {
        media?.setPlaying(it == Playback.PLAYING)
        if (it == Playback.RELEASED) media?.release()
    }

    private var watchingScreen = false
    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            gate.set(Blocker.SCREEN_OFF, intent.action == Intent.ACTION_SCREEN_OFF)
        }
    }

    /** Alpha changes have no callback, but each of them draws a frame. */
    private val preDraw = ViewTreeObserver.OnPreDrawListener {
        gate.set(Blocker.TRANSPARENT, isFadedOut())
        true
    }

    init {
        // The still picture covers the video until its first frame is there.
        texture?.let(::addView)
        addView(image)
    }

    fun setBlur(radiusDp: Int) {
        val radius = context.dp(radiusDp.toFloat())
        // CLAMP repeats edge pixels; DECAL would darken the borders.
        val effect = if (radiusDp > 0) RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP) else null
        image.setRenderEffect(effect)
        texture?.setRenderEffect(effect)
    }

    fun updatePlacement() {
        if (width == 0 || height == 0) return
        val rect = placement(this) ?: return
        val target = RectF(rect.left, rect.top, rect.right, rect.bottom)
        image.drawable?.let { image.imageMatrix = matrix(it.intrinsicWidth, it.intrinsicHeight, target) }
        // A TextureView stretches the video over its bounds, so the matrix starts from those.
        texture?.setTransform(matrix(width, height, target))
    }

    private fun matrix(width: Int, height: Int, target: RectF) = Matrix().apply {
        setRectToRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), target, Matrix.ScaleToFit.FILL)
    }

    private fun onVideoSize(width: Int, height: Int) {
        contentWidth = width
        contentHeight = height
        updatePlacement()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updatePlacement()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (media == null) return
        viewTreeObserver.addOnPreDrawListener(preDraw)
        watchScreen()
        gate.set(Blocker.DETACHED, false)
    }

    /** With the screen off, a window stays visible as far as its views can tell. */
    private fun watchScreen() = try {
        context.registerReceiver(
            screenReceiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_SCREEN_ON) },
        )
        watchingScreen = true
        gate.set(Blocker.SCREEN_OFF, !context.getSystemService(PowerManager::class.java).isInteractive)
    } catch (e: RuntimeException) {
        // For example too many receivers. An exception here would take the host process down.
        wallpaper.onError("Cannot watch the screen state", e)
    }

    /**
     * An app in the background keeps its views and their surfaces, so nothing else would free the
     * decoder. Android also reports GONE here right before the view is detached.
     */
    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        gate.set(Blocker.WINDOW_HIDDEN, visibility != VISIBLE)
    }

    /** Covers sub-pages and every other hidden parent. */
    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        gate.set(Blocker.HIDDEN, !isVisible)
    }

    override fun onDetachedFromWindow() {
        if (media != null) {
            gate.set(Blocker.DETACHED, true)
            viewTreeObserver.removeOnPreDrawListener(preDraw)
            if (watchingScreen) context.unregisterReceiver(screenReceiver)
            watchingScreen = false
        }
        super.onDetachedFromWindow()
    }

    private fun isFadedOut(): Boolean {
        var view: View? = this
        while (view != null) {
            if (view.alpha <= 0f) return true
            view = view.parent as? View
        }
        return false
    }
}
