package com.dawidjerka.staminaplayer

import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.DanceConfig
import com.dawidjerka.staminaplayer.model.DanceStyle
import com.dawidjerka.staminaplayer.model.LibraryTrack
import com.dawidjerka.staminaplayer.model.MusicLibrary
import com.dawidjerka.staminaplayer.model.SessionConfig
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MusicLibraryTest {
    private val waltz = Dance.SLOW_WALTZ
    private val tango = Dance.TANGO
    private val plan = SessionConfig(
        DanceStyle.STANDARD,
        listOf(DanceConfig(waltz), DanceConfig(Dance.QUICKSTEP, enabled = false), DanceConfig(tango))
    )
    private val first = LibraryTrack("one", "Same title", waltz)
    private val second = LibraryTrack("two", "Same title", tango)

    @Test
    fun `unassigned tracks do not satisfy a missing dance`() {
        val library = MusicLibrary(listOf(first, second.copy(dance = null)))
        assertEquals(listOf(tango), library.missing(plan))
        assertThrows(IllegalArgumentException::class.java) { library.playlist(plan) }
    }

    @Test
    fun `one URI cannot appear under two dances`() {
        assertThrows(IllegalArgumentException::class.java) {
            MusicLibrary(listOf(first, first.copy(dance = tango)))
        }
    }

    @Test
    fun `changing a dance removes the old assignment`() {
        val library = MusicLibrary(listOf(first.copy(dance = tango)))
        assertEquals(listOf(waltz), library.missing(plan))
    }

    @Test
    fun `same title with different URIs can serve different dances`() {
        val playlist = MusicLibrary(listOf(first, second)).playlist(plan)
        assertEquals(listOf(waltz, tango), playlist.keys.toList())
        assertEquals(listOf("one", "two"), playlist.values.toList())
    }

    @Test
    fun `multiple tracks may belong to one dance`() {
        val library = MusicLibrary(listOf(first, second, second.copy(uri = "three")))
        val choices = (0..50).map { library.playlist(plan, Random(it)).getValue(tango) }
        assertEquals(setOf("two", "three"), choices.toSet())
    }
}
