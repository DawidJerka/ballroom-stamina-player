package com.dawidjerka.staminaplayer

import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.DanceConfig
import com.dawidjerka.staminaplayer.model.DanceStyle
import com.dawidjerka.staminaplayer.model.SessionConfig
import com.dawidjerka.staminaplayer.playback.MusicPlayer
import com.dawidjerka.staminaplayer.playback.TrainingPhase
import com.dawidjerka.staminaplayer.ui.TrainingUiState
import com.dawidjerka.staminaplayer.ui.TrainingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrainingViewModelTest {
    private val playlist = mapOf(Dance.SLOW_WALTZ to "waltz", Dance.TANGO to "tango")
    private val createdFor = mutableListOf<Map<Dance, String>>()
    private val clock = TestCoroutineScheduler()
    private lateinit var vm: TrainingViewModel
    private val waltz = DanceConfig(Dance.SLOW_WALTZ, durationSeconds = 3, tempo = 0.85f)
    private val tango = DanceConfig(Dance.TANGO, durationSeconds = 2)
    private val plan = SessionConfig(
        DanceStyle.STANDARD,
        listOf(waltz, DanceConfig(Dance.QUICKSTEP, enabled = false), tango),
        breakDurationSeconds = 1
    )
    private val running get() = vm.uiState.value as TrainingUiState.Running

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher(clock))
        vm = TrainingViewModel(
            playerFactory = { tracks ->
                createdFor += tracks
                player
            },
            clock = { clock.currentTime }
        )
    }

    @After
    fun cleanup() {
        vm.stop()
        Dispatchers.resetMain()
    }

    private fun advance(ms: Long) {
        clock.advanceTimeBy(ms)
        clock.runCurrent()
    }

    @Test
    fun `intro previews the first enabled dance`() {
        assertEquals(TrainingUiState.Idle, vm.uiState.value)
        vm.start(plan)
        assertEquals(TrainingPhase.Intro, running.phase)
        assertEquals(5, running.remainingSeconds)
        assertEquals(Dance.SLOW_WALTZ, running.nextDance)
        assertEquals(2, running.danceCount)
        assertFalse(running.canGoBack)
    }

    @Test
    fun `countdown updates current and next dance through break and finish`() {
        vm.start(plan)
        advance(5000)
        assertEquals(TrainingPhase.Dancing(waltz), running.phase)
        assertEquals(1, running.danceNumber)
        assertEquals(Dance.TANGO, running.nextDance)
        advance(3000)
        assertEquals(TrainingPhase.Break(tango), running.phase)
        assertEquals(Dance.TANGO, running.nextDance)
        assertTrue(running.canGoBack)
        advance(1000)
        assertEquals(2, running.danceNumber)
        assertNull(running.nextDance)
        advance(2000)
        assertEquals(TrainingUiState.Finished, vm.uiState.value)
    }

    @Test
    fun `paused navigation changes the dance without resuming`() {
        vm.start(plan)
        vm.next()
        vm.togglePause()
        vm.next()
        advance(8000)
        assertTrue(running.paused)
        assertEquals(TrainingPhase.Dancing(tango), running.phase)
        vm.previous()
        assertEquals(TrainingPhase.Dancing(waltz), running.phase)
        vm.togglePause()
        advance(1000)
        assertEquals(2, running.remainingSeconds)
    }

    @Test
    fun `stop clears the previous session before starting a new plan`() {
        vm.start(plan)
        vm.stop()
        advance(12000)
        assertEquals(TrainingUiState.Idle, vm.uiState.value)
        vm.start(plan.copy(dances = listOf(tango)))
        assertEquals(1, running.danceCount)
        assertEquals(Dance.TANGO, running.nextDance)
    }

    @Test
    fun `repeated start preserves countdown and restart repeats finished plan`() {
        vm.start(plan)
        advance(2000)
        vm.start(plan)
        assertEquals(3, running.remainingSeconds)
        vm.next()
        vm.next()
        vm.next()
        assertEquals(TrainingUiState.Finished, vm.uiState.value)
        vm.restart()
        assertEquals(TrainingPhase.Intro, running.phase)
        assertEquals(5, running.remainingSeconds)
    }

    @Test
    fun `silent training never creates a player`() {
        vm.start(plan)
        advance(11000)
        assertTrue(createdFor.isEmpty())
    }

    @Test
    fun `factory receives the playlist once per session and not on repeat`() {
        vm.start(plan, playlist)
        vm.start(plan, playlist)
        advance(11000)
        vm.restart()
        assertEquals(listOf(playlist), createdFor)
        vm.stop()
        val other = playlist + (Dance.TANGO to "another")
        vm.start(plan, other)
        assertEquals(listOf(playlist, other), createdFor)
    }

    private class FakeMusicPlayer : MusicPlayer {
        val events = mutableListOf<String>()
        lateinit var fail: () -> Unit
        lateinit var interrupt: () -> Unit

        override fun prepare(onError: () -> Unit, onInterrupted: () -> Unit) {
            fail = onError
            interrupt = onInterrupted
            events += "prepare"
        }

        val selected = mutableListOf<Dance>()
        override fun rewind(dance: Dance, tempo: Float) {
            selected += dance
            events += "rewind $tempo"
        }
        override fun play() { events += "play" }
        override fun pause() { events += "pause" }
        override fun stop() { events += "stop" }
        override fun release() { events += "release" }
    }

    private val player = FakeMusicPlayer()

    @Test
    fun `one track plays only during dances with the configured tempo`() {
        vm.start(plan, playlist)
        advance(4999)
        assertEquals(listOf("prepare"), player.events)
        advance(3000)
        assertEquals(listOf("prepare", "rewind 0.85", "play"), player.events)
        advance(1)
        assertEquals("pause", player.events.last())
        advance(3000)
        assertEquals(listOf(Dance.SLOW_WALTZ, Dance.TANGO), player.selected)
        assertEquals(
            listOf("prepare", "rewind 0.85", "play", "pause", "rewind 1.0", "play", "stop"),
            player.events
        )
    }

    @Test
    fun `resume continues at the paused position`() {
        vm.start(plan, playlist)
        vm.next()
        vm.togglePause()
        advance(5000)
        vm.togglePause()
        assertEquals(listOf("prepare", "rewind 0.85", "play", "pause", "play"), player.events)
    }

    @Test
    fun `skipping while paused changes tempo without starting audio`() {
        vm.start(plan, playlist)
        vm.togglePause()
        vm.next()
        vm.next()
        vm.previous()
        assertEquals(listOf("prepare", "rewind 0.85", "rewind 1.0", "rewind 0.85"), player.events)
        vm.togglePause()
        assertEquals("play", player.events.last())
    }

    @Test
    fun `without breaks each dance still rewinds the track`() {
        vm.start(plan.copy(breakDurationSeconds = 0), playlist)
        advance(8000)
        assertEquals(listOf("pause", "rewind 1.0", "play"), player.events.takeLast(3))
    }

    @Test
    fun `repeat prepares the track again and leaving releases it once`() {
        vm.start(plan, playlist)
        advance(11000)
        vm.restart()
        advance(5000)
        vm.stop()
        vm.stop()
        advance(20000)
        assertEquals(listOf("stop", "prepare", "rewind 0.85", "play", "release"), player.events.takeLast(5))
        assertEquals(1, player.events.count { it == "release" })
    }

    @Test
    fun `audio interruption freezes the countdown until manual resume`() {
        vm.start(plan, playlist)
        advance(6000)
        player.interrupt()
        advance(10000)
        assertTrue(running.paused)
        assertEquals(2, running.remainingSeconds)
        assertEquals("pause", player.events.last())
        vm.togglePause()
        assertEquals("play", player.events.last())
    }

    @Test
    fun `unreadable file allows silent continuation and does not affect a new session`() {
        vm.start(plan, playlist)
        player.fail()
        assertTrue(running.audioFailed)
        assertTrue(running.paused)
        vm.togglePause()
        advance(11000)
        assertEquals(TrainingUiState.Finished, vm.uiState.value)
        assertEquals(listOf("prepare", "release"), player.events)
        vm.stop()
        vm.start(plan)
        player.fail()
        assertFalse(running.audioFailed)
        assertFalse(running.paused)
    }
}
