package com.dawidjerka.staminaplayer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.SessionConfig
import com.dawidjerka.staminaplayer.playback.MonotonicClock
import com.dawidjerka.staminaplayer.playback.MusicPlayer
import com.dawidjerka.staminaplayer.playback.MusicPlayerFactory
import com.dawidjerka.staminaplayer.playback.TrainingPhase
import com.dawidjerka.staminaplayer.playback.TrainingSessionEngine
import com.dawidjerka.staminaplayer.playback.TrainingState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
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
        val canGoBack: Boolean,
        val audioFailed: Boolean = false
    ) : TrainingUiState
}

@HiltViewModel
class TrainingViewModel @Inject constructor(
    private val playerFactory: MusicPlayerFactory,
    private val clock: MonotonicClock
) : ViewModel() {
    private val mutableState = MutableStateFlow<TrainingUiState>(TrainingUiState.Idle)
    val uiState = mutableState.asStateFlow()

    private var engine: TrainingSessionEngine? = null
    private var observer: Job? = null

    private var music: MusicPlayer? = null
    private var audioFailed = false

    fun start(config: SessionConfig, playlist: Map<Dance, String>? = null) {
        if (engine != null) return
        val dances = config.dances.filter { it.enabled }
        val session = TrainingSessionEngine(config, viewModelScope, nowMillis = clock::nowMillis)
        music = playlist?.let(playerFactory::create)
        engine = session
        session.start()
        prepareMusic()
        observer = viewModelScope.launch {
            session.state.collect { state ->
                syncMusic(state)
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
                            canGoBack = index > 0,
                            audioFailed = audioFailed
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
    fun pause() { engine?.pause() }

    fun restart() {
        if (engine?.state?.value != TrainingState.Finished) return
        engine?.start()
        prepareMusic()
    }

    private fun prepareMusic() {
        val player = music ?: return
        player.prepare(
            onError = {
                if (music === player) {
                    music = null
                    player.release()
                    audioFailed = true
                    pause()
                    val running = mutableState.value as? TrainingUiState.Running
                    if (running != null) mutableState.value = running.copy(audioFailed = true)
                }
            },
            onInterrupted = { if (music === player) pause() }
        )
    }

    // Only phase changes and pause transitions should affect the player, never timer ticks.
    private fun syncMusic(state: TrainingState) {
        val player = music ?: return
        if (state == TrainingState.Finished) {
            player.stop()
            return
        }
        val active = state as? TrainingState.Active ?: return
        val previous = mutableState.value as? TrainingUiState.Running
        val dance = active.phase as? TrainingPhase.Dancing
        val changed = active.phase != previous?.phase
        if (previous?.phase is TrainingPhase.Dancing && !previous.paused && (changed || active.paused)) {
            player.pause()
        }
        if (dance != null) {
            if (changed) player.rewind(dance.config.dance, dance.config.tempo)
            if (!active.paused && (changed || previous?.paused == true)) player.play()
        }
    }

    override fun onCleared() = stop()

    fun stop() {
        observer?.cancel()
        observer = null
        engine?.stop()
        engine = null
        music?.release()
        music = null
        audioFailed = false
        mutableState.value = TrainingUiState.Idle
    }
}
