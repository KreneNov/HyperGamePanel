package com.gtpanel.module.ui

/** Playback behind a [MediaView]. Implementations report failures and never throw. */
internal interface MovingMedia {
    fun setPlaying(playing: Boolean)

    /** Frees decoder and memory. Playback can be requested again afterwards. */
    fun release()
}
