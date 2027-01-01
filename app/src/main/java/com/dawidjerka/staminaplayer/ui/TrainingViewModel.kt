package com.dawidjerka.staminaplayer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.SessionConfig
import com.dawidjerka.staminaplayer.playback.TrainingPhase
import com.dawidjerka.staminaplayer.playback.TrainingSessionEngine
import com.dawidjerka.staminaplayer.playback.TrainingState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface TrainingUiState {
    data object Idle : TrainingUiState
    data object Finished : TrainingUiState

    data class Running(
        val phase: TrainingPhase,
        val remainingSeconds: Int,
        val paused: Boolean,
        val danceNumber: Int,
        val danceCount: Int,
        val nextDance: Dance?,
        val canGoBack: Boolean
    ) : TrainingUiState
}

class TrainingViewModel(
    private val nowMillis: () -> Long = { System.nanoTime() / 1_000_000 }
) : ViewModel() {
    private val mutableState = MutableStateFlow<TrainingUiState>(TrainingUiState.Idle)
    val uiState = mutableState.asStateFlow()

    private var engine: TrainingSessionEngine? = null
    private var observer: Job? = null

    fun start(config: SessionConfig) {
        if (engine != null) return
        val dances = config.dances.filter { it.enabled }
        val session = TrainingSessionEngine(config, viewModelScope, nowMillis = nowMillis)
        engine = session
        session.start()
        observer = viewModelScope.launch {
            session.state.collect { state ->
                mutableState.value = when (state) {
                    TrainingState.Idle -> TrainingUiState.Idle
                    TrainingState.Finished -> TrainingUiState.Finished
                    is TrainingState.Active -> {
                        val phase = state.phase
                        val index = when (phase) {
                            TrainingPhase.Intro -> 0
                            is TrainingPhase.Break -> dances.indexOf(phase.nextDance)
                            is TrainingPhase.Dancing -> dances.indexOf(phase.config)
                        }
                        val nextIndex = if (phase is TrainingPhase.Dancing) index + 1 else index
                        TrainingUiState.Running(
                            phase = phase,
                            remainingSeconds = state.remainingSeconds,
                            paused = state.paused,
                            danceNumber = index + 1,
                            danceCount = dances.size,
                            nextDance = dances.getOrNull(nextIndex)?.dance,
                            canGoBack = index > 0
                        )
                    }
                }
            }
        }
    }

    fun togglePause() {
        val active = engine?.state?.value as? TrainingState.Active ?: return
        if (active.paused) engine?.resume() else engine?.pause()
    }

    fun next() { engine?.next() }
    fun previous() { engine?.previous() }
    fun restart() { engine?.start() }

    fun stop() {
        observer?.cancel()
        observer = null
        engine?.stop()
        engine = null
        mutableState.value = TrainingUiState.Idle
    }
}
