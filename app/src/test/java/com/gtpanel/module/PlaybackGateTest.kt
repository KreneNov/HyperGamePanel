package com.gtpanel.module

import com.gtpanel.module.ui.Playback
import com.gtpanel.module.ui.Playback.PAUSED
import com.gtpanel.module.ui.Playback.PLAYING
import com.gtpanel.module.ui.Playback.RELEASED
import com.gtpanel.module.ui.PlaybackGate
import com.gtpanel.module.ui.PlaybackGate.Blocker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PlaybackGateTest {

    private val changes = mutableListOf<Playback>()
    private val gate = PlaybackGate { changes += it }

    /** In the order Android reports it for a view that joins a visible window. */
    private fun open() {
        gate.set(Blocker.DETACHED, false)
        gate.set(Blocker.WINDOW_HIDDEN, false)
        gate.set(Blocker.HIDDEN, false)
    }

    @Test
    fun `does not play until the view is attached and visible`() {
        gate.set(Blocker.DETACHED, false)
        gate.set(Blocker.WINDOW_HIDDEN, false)
        assertFalse(PLAYING in changes)
        gate.set(Blocker.HIDDEN, false)
        assertEquals(PLAYING, changes.last())
    }

    @Test
    fun `any single blocker stops playback at once`() {
        for (blocker in Blocker.entries) {
            open()
            changes.clear()
            gate.set(blocker, true)
            gate.set(blocker, false)
            assertEquals("$blocker", 2, changes.size)
            assertEquals("$blocker", PLAYING, changes.last())
        }
    }

    @Test
    fun `short interruptions keep the decoder`() {
        for (blocker in listOf(Blocker.HIDDEN, Blocker.TRANSPARENT, Blocker.SCREEN_OFF, Blocker.OWNER)) {
            open()
            gate.set(blocker, true)
            assertEquals("$blocker", PAUSED, changes.last())
            gate.set(blocker, false)
        }
    }

    /** An activity pauses first, and its window only goes away some time later. */
    @Test
    fun `an app that goes to the background gives up its decoder`() {
        open()
        changes.clear()
        gate.set(Blocker.OWNER, true)
        gate.set(Blocker.WINDOW_HIDDEN, true)
        gate.set(Blocker.HIDDEN, true)
        assertEquals(listOf(PAUSED, RELEASED), changes)

        changes.clear()
        gate.set(Blocker.WINDOW_HIDDEN, false)
        gate.set(Blocker.HIDDEN, false)
        gate.set(Blocker.OWNER, false)
        assertEquals(PLAYING, changes.last())
    }

    @Test
    fun `resumes only when the last blocker is gone`() {
        open()
        changes.clear()
        gate.set(Blocker.HIDDEN, true)
        gate.set(Blocker.SCREEN_OFF, true)
        gate.set(Blocker.HIDDEN, false)
        assertEquals(listOf(PAUSED), changes)
        gate.set(Blocker.SCREEN_OFF, false)
        assertEquals(listOf(PAUSED, PLAYING), changes)
    }

    @Test
    fun `repeated reports change nothing`() {
        open()
        changes.clear()
        repeat(3) { gate.set(Blocker.TRANSPARENT, false) }
        repeat(3) { gate.set(Blocker.TRANSPARENT, true) }
        assertEquals(listOf(PAUSED), changes)
    }
}
