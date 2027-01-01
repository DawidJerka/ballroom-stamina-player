package com.dawidjerka.staminaplayer.playback

import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.SessionConfig
import com.dawidjerka.staminaplayer.ui.TrainingUiState
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

fun interface TrainingServiceLauncher {
    fun launch()
}

/** Main-thread bridge between activity instances and the service that owns each run. */
@Singleton
class TrainingController @Inject constructor(
    private val clock: MonotonicClock,
    private val launcher: TrainingServiceLauncher
) {
    private data class Plan(val config: SessionConfig, val playlist: Map<Dance, String>?)

    private var plan: Plan? = null
    val hasAudio: Boolean get() = plan?.playlist != null && !audioFailed
    private var owner: CoroutineScope? = null
    private val mutableState = MutableStateFlow<TrainingUiState>(TrainingUiState.Idle)
    val uiState = mutableState.asStateFlow()

    private var engine: TrainingSessionEngine? = null
    private var observer: Job? = null

    private var music: MusicPlayer? = null
    private var audioFailed = false

    fun start(config: SessionConfig, playlist: Map<Dance, String>? = null) {
        if (mutableState.value != TrainingUiState.Idle) return
        plan = Plan(config, playlist)
        requestStart()
    }

    private fun requestStart() {
        mutableState.value = TrainingUiState.Starting
        try {
            launcher.launch()
        } catch (_: IllegalStateException) {
            stop()
        } catch (_: SecurityException) {
            stop()
        }
    }

    fun attach(scope: CoroutineScope, playerFactory: MusicPlayerFactory) {
        if (mutableState.value != TrainingUiState.Starting) return
        val (config, playlist) = plan ?: return
        owner = scope
        val dances = config.dances.filter { it.enabled }
        val session = TrainingSessionEngine(config, scope, nowMillis = clock::nowMillis)
        music = playlist?.let(playerFactory::create)
        engine = session
        session.start()
        prepareMusic()
        observer = scope.launch {
            session.state.collect { state ->
                syncMusic(state)
                mutableState.value = when (state) {
                    TrainingState.Idle -> TrainingUiState.Idle
                    TrainingState.Finished -> {
                        releaseRun()
                        TrainingUiState.Finished
                    }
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

    fun resume() { engine?.resume() }

    fun restart() {
        if (mutableState.value == TrainingUiState.Finished) requestStart()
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

    fun detach(scope: CoroutineScope) {
        if (owner === scope) stop()
    }

    fun stop() {
        releaseRun()
        plan = null
        mutableState.value = TrainingUiState.Idle
    }

    private fun releaseRun() {
        owner = null
        observer?.cancel()
        observer = null
        engine?.stop()
        engine = null
        music?.release()
        music = null
        audioFailed = false
    }
}
