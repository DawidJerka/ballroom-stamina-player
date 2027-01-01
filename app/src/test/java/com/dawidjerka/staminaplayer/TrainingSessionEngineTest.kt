package com.dawidjerka.staminaplayer

import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.DanceConfig
import com.dawidjerka.staminaplayer.model.DanceStyle
import com.dawidjerka.staminaplayer.model.SessionConfig
import com.dawidjerka.staminaplayer.playback.TrainingPhase
import com.dawidjerka.staminaplayer.playback.TrainingSessionEngine
import com.dawidjerka.staminaplayer.playback.TrainingState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrainingSessionEngineTest {
    private val waltz = DanceConfig(Dance.SLOW_WALTZ, durationSeconds = 3, tempo = 0.8f)
    private val tango = DanceConfig(Dance.TANGO, durationSeconds = 2)
    private val plan = SessionConfig(
        DanceStyle.STANDARD,
        listOf(waltz, DanceConfig(Dance.QUICKSTEP, enabled = false), tango),
        breakDurationSeconds = 2
    )

    private fun TestScope.engine(config: SessionConfig = plan, intro: Int = 0) =
        TrainingSessionEngine(config, backgroundScope, intro) { testScheduler.currentTime }

    private fun TestScope.elapse(milliseconds: Long) {
        advanceTimeBy(milliseconds)
        runCurrent()
    }

    private fun TrainingSessionEngine.expect(
        phase: TrainingPhase, seconds: Int, paused: Boolean = false
    ) = assertEquals(TrainingState.Active(phase, seconds, paused), state.value)

    @Test
    fun `full session skips disabled dances and finishes without trailing break`() = runTest {
        val engine = engine(intro = 1)
        assertEquals(TrainingState.Idle, engine.state.value)
        engine.start()
        engine.expect(TrainingPhase.Intro, 1)
        elapse(1000)
        engine.expect(TrainingPhase.Dancing(waltz), 3)
        elapse(3000)
        engine.expect(TrainingPhase.Break(tango), 2)
        elapse(2000)
        engine.expect(TrainingPhase.Dancing(tango), 2)
        elapse(2000)
        assertEquals(TrainingState.Finished, engine.state.value)
    }

    @Test
    fun `tempo does not extend wall time and zero break is skipped`() = runTest {
        val engine = engine(plan.copy(breakDurationSeconds = 0))
        engine.start()
        elapse(2999)
        engine.expect(TrainingPhase.Dancing(waltz), 1)
        elapse(1)
        engine.expect(TrainingPhase.Dancing(tango), 2)
    }

    @Test
    fun `pause preserves fractional seconds and repeated controls are idempotent`() = runTest {
        val engine = engine()
        engine.start()
        elapse(1750)
        engine.start()
        engine.pause()
        elapse(5000)
        engine.pause()
        engine.expect(TrainingPhase.Dancing(waltz), 2, paused = true)
        engine.resume()
        elapse(249)
        engine.resume()
        engine.expect(TrainingPhase.Dancing(waltz), 2)
        elapse(1)
        engine.expect(TrainingPhase.Dancing(waltz), 1)
        elapse(1000)
        engine.expect(TrainingPhase.Break(tango), 2)
    }

    @Test
    fun `navigation includes breaks in both directions and retains pause`() = runTest {
        val engine = engine(intro = 5)
        engine.start()
        engine.next()
        engine.previous()
        engine.expect(TrainingPhase.Dancing(waltz), 3)
        engine.pause()
        engine.next()
        elapse(4000)
        engine.expect(TrainingPhase.Break(tango), 2, paused = true)
        engine.next()
        engine.expect(TrainingPhase.Dancing(tango), 2, paused = true)
        engine.previous()
        engine.expect(TrainingPhase.Break(tango), 2, paused = true)
        engine.previous()
        engine.expect(TrainingPhase.Dancing(waltz), 3, paused = true)
        engine.resume()
        elapse(3000)
        engine.previous()
        engine.expect(TrainingPhase.Dancing(waltz), 3)
        elapse(3000)
        engine.next()
        engine.expect(TrainingPhase.Dancing(tango), 2)
        engine.next()
        assertEquals(TrainingState.Finished, engine.state.value)
    }

    @Test
    fun `zero breaks are skipped in both directions`() = runTest {
        val engine = engine(plan.copy(breakDurationSeconds = 0))
        engine.start()
        engine.next()
        engine.expect(TrainingPhase.Dancing(tango), 2)
        engine.previous()
        engine.expect(TrainingPhase.Dancing(waltz), 3)
    }

    @Test
    fun `stop cancels countdown and clears paused position`() = runTest {
        val engine = engine()
        engine.start()
        elapse(1500)
        engine.stop()
        elapse(5000)
        assertEquals(TrainingState.Idle, engine.state.value)
        engine.start()
        engine.pause()
        engine.stop()
        engine.resume()
        assertEquals(TrainingState.Idle, engine.state.value)
        engine.start()
        engine.expect(TrainingPhase.Dancing(waltz), 3)
    }

    @Test
    fun `single dance can restart after completion`() = runTest {
        val engine = engine(plan.copy(dances = listOf(tango)))
        engine.start()
        elapse(2000)
        assertEquals(TrainingState.Finished, engine.state.value)
        engine.start()
        engine.expect(TrainingPhase.Dancing(tango), 2)
    }

    @Test
    fun `delayed tick catches up across multiple phases`() = runTest {
        var offset = 0L
        val engine = TrainingSessionEngine(plan, backgroundScope, 0) {
            testScheduler.currentTime + offset
        }
        engine.start()
        offset = 5000
        elapse(1000)
        engine.expect(TrainingPhase.Dancing(tango), 1)
        elapse(1000)
        assertEquals(TrainingState.Finished, engine.state.value)
    }

    @Test
    fun `invalid plans fail before starting`() = runTest {
        val invalid = listOf(
            plan.copy(dances = emptyList()),
            plan.copy(dances = listOf(waltz.copy(enabled = false))),
            plan.copy(dances = listOf(waltz.copy(durationSeconds = 0))),
            plan.copy(dances = listOf(waltz.copy(tempo = Float.NaN))),
            plan.copy(breakDurationSeconds = -1)
        )
        invalid.forEach { assertThrows(IllegalArgumentException::class.java) { engine(it) } }
        assertThrows(IllegalArgumentException::class.java) { engine(intro = -1) }
        Unit
    }
}
