package com.dawidjerka.staminaplayer.playback

import com.dawidjerka.staminaplayer.model.DanceConfig
import com.dawidjerka.staminaplayer.model.SessionConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface TrainingState {
    data object Idle : TrainingState
    data object Finished : TrainingState

    data class Active(
        val phase: TrainingPhase,
        val remainingSeconds: Int,
        val paused: Boolean
    ) : TrainingState
}

sealed interface TrainingPhase {
    data object Intro : TrainingPhase
    data class Dancing(val config: DanceConfig) : TrainingPhase
    data class Break(val nextDance: DanceConfig) : TrainingPhase
}

/**
 * One reusable training plan. Call controls on the same single-thread dispatcher
 * as the supplied scope. Cancelling the scope also cancels the countdown.
 */
class TrainingSessionEngine(
    config: SessionConfig,
    private val scope: CoroutineScope,
    introSeconds: Int = 5,
    private val nowMillis: () -> Long = { System.nanoTime() / 1_000_000 }
) {
    private data class Step(val phase: TrainingPhase, val seconds: Int)

    private val steps = buildList {
        val dances = config.dances.filter { it.enabled }
        require(dances.isNotEmpty()) { "Select at least one dance" }
        require(introSeconds >= 0 && config.breakDurationSeconds >= 0)
        if (introSeconds > 0) add(Step(TrainingPhase.Intro, introSeconds))
        dances.forEachIndexed { index, dance ->
            require(dance.durationSeconds > 0 && dance.tempo.isFinite() && dance.tempo > 0f)
            if (index > 0 && config.breakDurationSeconds > 0) {
                add(Step(TrainingPhase.Break(dance), config.breakDurationSeconds))
            }
            add(Step(TrainingPhase.Dancing(dance), dance.durationSeconds))
        }
    }

    private val mutableState = MutableStateFlow<TrainingState>(TrainingState.Idle)
    val state = mutableState.asStateFlow()

    private var index = 0
    private var deadline = 0L
    private var pausedMillis: Long? = null
    private var timer: Job? = null

    fun start() {
        if (state.value is TrainingState.Active) return
        enter(0)
    }

    fun stop() = end(TrainingState.Idle)

    fun pause() {
        if (state.value !is TrainingState.Active || pausedMillis != null) return
        val now = nowMillis()
        if (!advance(now)) return
        pausedMillis = deadline - now
        publish(now)
    }

    fun resume() {
        val remaining = pausedMillis ?: return
        val now = nowMillis()
        pausedMillis = null
        deadline = now + remaining
        publish(now)
    }

    fun next() = skip(1)

    fun previous() = skip(-1)

    private fun skip(direction: Int) {
        if (state.value !is TrainingState.Active) return
        if (pausedMillis == null && !advance(nowMillis())) return
        var target = index + direction
        while (target in steps.indices && steps[target].phase !is TrainingPhase.Dancing) {
            target += direction
        }
        when {
            target < 0 -> return
            target >= steps.size -> end(TrainingState.Finished)
            else -> enter(target)
        }
    }

    private fun enter(target: Int) {
        index = target
        val now = nowMillis()
        val duration = steps[index].seconds * 1000L
        deadline = now + duration
        if (pausedMillis != null) pausedMillis = duration
        publish(now)
    }

    // Keep the original timeline even if the dispatcher wakes up late.
    private fun advance(now: Long): Boolean {
        while (now >= deadline) {
            if (++index >= steps.size) {
                end(TrainingState.Finished)
                return false
            }
            deadline += steps[index].seconds * 1000L
        }
        return true
    }

    private fun publish(now: Long) {
        timer?.cancel()
        val remaining = pausedMillis ?: (deadline - now)
        val seconds = ((remaining + 999) / 1000).toInt()
        timer = if (pausedMillis == null) {
            scope.launch {
                delay((remaining - 1) % 1000 + 1)
                val tick = nowMillis()
                if (advance(tick)) publish(tick)
            }
        } else null
        mutableState.value = TrainingState.Active(steps[index].phase, seconds, pausedMillis != null)
    }

    private fun end(result: TrainingState) {
        timer?.cancel()
        timer = null
        pausedMillis = null
        mutableState.value = result
    }
}
