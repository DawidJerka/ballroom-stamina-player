package com.dawidjerka.staminaplayer

import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.DanceConfig
import com.dawidjerka.staminaplayer.model.DanceStyle
import com.dawidjerka.staminaplayer.model.SessionConfig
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
        vm = TrainingViewModel { clock.currentTime }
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
}
