package com.gtpanel.module.ui

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView

/**
 * Plays a silent video in a loop on [texture]. The player only exists while there is a surface, and
 * is not created before playback is wanted for the first time.
 */
internal class LoopingVideo(
    private val texture: TextureView,
    private val wallpaper: Wallpaper,
    private val onSize: (width: Int, height: Int) -> Unit,
    /** True from the first frame on, false when the texture has nothing to show any more. */
    private val onShown: (Boolean) -> Unit,
) : MovingMedia, TextureView.SurfaceTextureListener {

    private val load = BackgroundLoad(discard = MediaPlayer::release)
    private var surface: Surface? = null
    private var player: MediaPlayer? = null
    private var prepared = false
    private var shown = false
    private var playing = false
    private var failed = false

    init {
        texture.surfaceTextureListener = this
    }

    override fun setPlaying(playing: Boolean) = guarded("play/pause") {
        this.playing = playing
        val player = player
        when {
            player == null -> if (playing) open()
            !prepared -> Unit // onPrepared looks at the flag.
            playing -> player.start()
            else -> player.pause()
        }
    }

    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) = guarded("surface") {
        surface = Surface(texture)
        if (playing) open()
    }

    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = Unit

    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) {
        if (shown || !prepared) return
        shown = true
        onShown(true)
    }

    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
        release()
        surface?.release()
        surface = null
        return true // The view releases the SurfaceTexture.
    }

    private fun open() {
        if (surface == null || failed || load.isRunning) return
        load.start(::createPlayer) { result ->
            result.onSuccess { guarded("prepare") { prepare(it) } }.onFailure { fail("open", it) }
        }
    }

    /** Off the main thread: opening the file may have to start the module app first. */
    private fun createPlayer(): MediaPlayer {
        val player = MediaPlayer()
        try {
            // The player keeps its own duplicate of the descriptor, so ours is closed right away.
            wallpaper.open().use { player.setDataSource(it.fileDescriptor) }
        } catch (t: Throwable) {
            player.release()
            throw t
        }
        return player
    }

    private fun prepare(player: MediaPlayer) {
        this.player = player
        player.setOnVideoSizeChangedListener { _, width, height ->
            // Already upright: the player swaps the sides of a rotated video.
            if (width > 0 && height > 0) guarded("resize") { onSize(width, height) }
        }
        player.setOnPreparedListener {
            guarded("start") {
                prepared = true
                if (playing) it.start()
            }
        }
        player.setOnErrorListener { _, what, extra ->
            fail("playback", IllegalStateException("MediaPlayer error what=$what extra=$extra"))
            true
        }
        player.setSurface(surface)
        player.setVolume(0f, 0f)
        player.isLooping = true
        player.prepareAsync()
    }

    override fun release() {
        load.cancel()
        val player = player
        val wasPrepared = prepared
        this.player = null
        prepared = false
        if (player != null) {
            player.setOnVideoSizeChangedListener(null)
            player.setOnPreparedListener(null)
            player.setOnErrorListener(null)
            try {
                if (wasPrepared) player.stop()
            } catch (_: IllegalStateException) {
                // Already stopped by an error. Only release() matters then.
            }
            player.release()
        }
        if (shown) {
            shown = false
            onShown(false)
        }
    }

    private inline fun guarded(step: String, block: () -> Unit) = try {
        block()
    } catch (t: Throwable) {
        fail(step, t)
    }

    private fun fail(step: String, error: Throwable) {
        failed = true
        release()
        wallpaper.onError("Video wallpaper: $step failed, showing its first frame", error)
    }
}
