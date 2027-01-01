package com.dawidjerka.staminaplayer.ui

import androidx.lifecycle.ViewModel
import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.SessionConfig
import com.dawidjerka.staminaplayer.playback.TrainingController
import com.dawidjerka.staminaplayer.playback.TrainingPhase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

sealed interface TrainingUiState {
    data object Idle : TrainingUiState
    data object Starting : TrainingUiState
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
    private val controller: TrainingController
) : ViewModel() {
    val uiState = controller.uiState

    fun start(config: SessionConfig, playlist: Map<Dance, String>? = null) =
        controller.start(config, playlist)

    fun togglePause() = controller.togglePause()
    fun next() = controller.next()
    fun previous() = controller.previous()
    fun restart() = controller.restart()
    fun stop() = controller.stop()
}
