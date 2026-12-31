package com.gtpanel.module.ui

import java.util.EnumSet

enum class Playback {
    PLAYING,

    /** Keeps the decoder, so playback continues at once. For short interruptions. */
    PAUSED,

    /** Holds neither decoder nor file. For a window that may stay away for hours. */
    RELEASED,
}

/** Lets media play only while nothing blocks it. [onChange] is called for real changes only. */
class PlaybackGate(private val onChange: (Playback) -> Unit) {

    enum class Blocker(internal val releases: Boolean = false) {
        DETACHED(releases = true),

        /** The whole window is gone, for example because its app is in the background. */
        WINDOW_HIDDEN(releases = true),

        /** This view or a parent is not visible. */
        HIDDEN,

        /** A parent is faded out completely, which Android still counts as visible. */
        TRANSPARENT,
        SCREEN_OFF,

        /** The screen or panel that owns the view asked for a pause. */
        OWNER,
    }

    private val blockers = EnumSet.of(Blocker.DETACHED, Blocker.WINDOW_HIDDEN, Blocker.HIDDEN)
    private var state = Playback.RELEASED

    fun set(blocker: Blocker, blocked: Boolean) {
        if (blocked) blockers.add(blocker) else blockers.remove(blocker)
        val next = when {
            blockers.isEmpty() -> Playback.PLAYING
            blockers.any { it.releases } -> Playback.RELEASED
            else -> Playback.PAUSED
        }
        if (next == state) return
        state = next
        onChange(next)
    }
}
