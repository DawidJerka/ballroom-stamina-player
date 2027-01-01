package com.dawidjerka.staminaplayer

import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.DanceConfig
import com.dawidjerka.staminaplayer.model.DanceStyle
import com.dawidjerka.staminaplayer.model.SessionConfig
import com.dawidjerka.staminaplayer.playback.MusicPlayer
import com.dawidjerka.staminaplayer.playback.TrainingController
import com.dawidjerka.staminaplayer.playback.TrainingPhase
import com.dawidjerka.staminaplayer.ui.TrainingUiState
import com.dawidjerka.staminaplayer.ui.TrainingViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrainingViewModelTest {
    private val playlist = mapOf(Dance.SLOW_WALTZ to "waltz", Dance.TANGO to "tango")
    private val createdFor = mutableListOf<Map<Dance, String>>()
    private val clock = TestCoroutineScheduler()
    private lateinit var controller: TrainingController
    private lateinit var service: CoroutineScope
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
        service = CoroutineScope(Dispatchers.Main.immediate)
        controller = TrainingController(clock = { clock.currentTime }) {
            controller.attach(service) { tracks ->
                createdFor += tracks
                player
            }
        }
        vm = TrainingViewModel(controller)
    }

    @After
    fun cleanup() {
        vm.stop()
        service.cancel()
        Dispatchers.resetMain()
    }

    private fun advance(ms: Long) {
        clock.advanceTimeBy(ms)
        clock.runCurrent()
    }

    @Test
    fun `intro previews the first enabled dance`() {
        assertEquals(TrainingUiState.Idle, vm.uiState.value)
        vm.start(plan, playlist)
        assertEquals(TrainingPhase.Intro, running.phase)
        assertEquals(5, running.remainingSeconds)
        assertEquals(Dance.SLOW_WALTZ, running.nextDance)
        assertEquals(2, running.danceCount)
        assertFalse(running.canGoBack)
    }

    @Test
    fun `countdown updates current and next dance through break and finish`() {
        vm.start(plan, playlist)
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
        vm.start(plan, playlist)
        vm.next()
        vm.togglePause()
        vm.next()
        advance(8000)
        assertEquals(TrainingPhase.Break(tango), running.phase)
        vm.next()
        assertTrue(running.paused)
        assertEquals(TrainingPhase.Dancing(tango), running.phase)
        vm.previous()
        assertEquals(TrainingPhase.Break(tango), running.phase)
        vm.previous()
        assertEquals(TrainingPhase.Dancing(waltz), running.phase)
        vm.togglePause()
        advance(1000)
        assertEquals(2, running.remainingSeconds)
    }

    @Test
    fun `stop clears the previous session before starting a new plan`() {
        vm.start(plan, playlist)
        vm.stop()
        advance(12000)
        assertEquals(TrainingUiState.Idle, vm.uiState.value)
        vm.start(plan.copy(dances = listOf(tango)), mapOf(tango.dance to "tango"))
        assertEquals(1, running.danceCount)
        assertEquals(Dance.TANGO, running.nextDance)
    }

    @Test
    fun `repeated start preserves countdown and restart repeats finished plan`() {
        vm.start(plan, playlist)
        advance(2000)
        vm.start(plan, playlist)
        assertEquals(3, running.remainingSeconds)
        vm.next()
        vm.next()
        vm.next()
        vm.next()
        assertEquals(TrainingUiState.Finished, vm.uiState.value)
        vm.restart()
        assertEquals(TrainingPhase.Intro, running.phase)
        assertEquals(5, running.remainingSeconds)
    }

    @Test
    fun `missing blank and shared tracks are rejected before starting`() {
        val invalid = listOf(
            emptyMap(),
            mapOf(waltz.dance to "one"),
            playlist + (tango.dance to " "),
            playlist + (tango.dance to "waltz")
        )
        invalid.forEach { tracks ->
            assertThrows(IllegalArgumentException::class.java) { vm.start(plan, tracks) }
        }
        assertEquals(TrainingUiState.Idle, vm.uiState.value)
        assertTrue(createdFor.isEmpty())
    }

    @Test
    fun `repeat creates a fresh player with the same playlist`() {
        vm.start(plan, playlist)
        vm.start(plan, playlist)
        advance(11000)
        vm.restart()
        assertEquals(listOf(playlist, playlist), createdFor)
        vm.stop()
        val other = playlist + (Dance.TANGO to "another")
        vm.start(plan, other)
        assertEquals(listOf(playlist, playlist, other), createdFor)
    }

    @Test
    fun `new screen reconnects during break without resetting the session`() {
        vm.start(plan, playlist)
        advance(8100)
        vm = TrainingViewModel(controller)
        assertEquals(TrainingPhase.Break(tango), running.phase)
        advance(900)
        assertEquals(TrainingPhase.Dancing(tango), running.phase)
        assertEquals(1, createdFor.size)
        assertEquals("play", player.events.last())
    }

    @Test
    fun `service destruction releases audio and stops countdown`() {
        vm.start(plan, playlist)
        advance(6000)
        service.cancel()
        controller.detach(service)
        advance(5000)
        assertEquals(TrainingUiState.Idle, vm.uiState.value)
        assertEquals("release", player.events.last())
    }

    @Test
    fun `stopping before service connects prevents late playback`() {
        val delayed = TrainingController(clock = { clock.currentTime }) {}
        delayed.start(plan, playlist)
        assertEquals(TrainingUiState.Starting, delayed.uiState.value)
        delayed.stop()
        delayed.attach(service) { error("Unexpected player") }
        assertEquals(TrainingUiState.Idle, delayed.uiState.value)
    }

    @Test
    fun `a rejected service launch leaves setup usable`() {
        val rejected = TrainingController(clock = { clock.currentTime }) {
            throw IllegalStateException("Start not allowed")
        }
        rejected.start(plan, playlist)
        assertEquals(TrainingUiState.Idle, rejected.uiState.value)
        assertTrue(createdFor.isEmpty())
    }

    @Test
    fun `a stale service cannot stop a newer run`() {
        val stale = CoroutineScope(Dispatchers.Main.immediate)
        try {
            vm.start(plan, playlist)
            controller.detach(stale)
            advance(5000)
            assertEquals(TrainingPhase.Dancing(waltz), running.phase)
            assertEquals("play", player.events.last())
        } finally {
            stale.cancel()
        }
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
    fun `assigned tracks play only during dances with the configured tempo`() {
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
            listOf("prepare", "rewind 0.85", "play", "pause", "rewind 1.0", "play", "stop", "release"),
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
        vm.next()
        vm.previous()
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
    fun `each run releases its player exactly once`() {
        vm.start(plan, playlist)
        advance(11000)
        vm.restart()
        advance(5000)
        vm.stop()
        vm.stop()
        advance(20000)
        assertEquals(listOf("release", "prepare", "rewind 0.85", "play", "release"), player.events.takeLast(5))
        assertEquals(2, player.events.count { it == "release" })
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
    fun `playback failure ends the run and prevents silent continuation`() {
        vm.start(plan, playlist)
        val staleError = player.fail
        staleError()
        vm.togglePause()
        vm.next()
        vm.restart()
        advance(11000)
        assertEquals(TrainingUiState.AudioError, vm.uiState.value)
        assertEquals(listOf("prepare", "release"), player.events)
        vm.stop()
        vm.start(plan, playlist)
        assertEquals(TrainingPhase.Intro, running.phase)
    }

    @Test
    fun `next and previous pause audio during each break`() {
        vm.start(plan, playlist)
        vm.next()
        vm.next()
        assertEquals(TrainingPhase.Break(tango), running.phase)
        assertEquals("pause", player.events.last())
        vm.next()
        vm.previous()
        assertEquals(TrainingPhase.Break(tango), running.phase)
        assertEquals("pause", player.events.last())
        vm.previous()
        assertEquals(listOf(waltz.dance, tango.dance, waltz.dance), player.selected)
        assertEquals("play", player.events.last())
    }
}
