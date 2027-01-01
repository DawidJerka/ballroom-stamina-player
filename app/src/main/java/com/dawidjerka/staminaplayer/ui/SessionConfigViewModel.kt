package com.dawidjerka.staminaplayer.ui

import androidx.lifecycle.ViewModel
import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.DanceConfig
import com.dawidjerka.staminaplayer.model.DanceStyle
import com.dawidjerka.staminaplayer.model.SessionConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SessionConfigUiState(
    val style: DanceStyle = DanceStyle.STANDARD,
    private val allDances: List<DanceConfig> = Dance.entries.map { DanceConfig(it) },
    val breakSeconds: Int = 15
) {
    val dances = allDances.filter { it.dance.style == style }
    val canStart = dances.any { it.enabled }

    fun sessionOrNull(): SessionConfig? =
        if (canStart) SessionConfig(style, dances.filter { it.enabled }, breakSeconds) else null

    internal fun editDances(transform: (DanceConfig) -> DanceConfig) =
        copy(allDances = allDances.map { if (it.dance.style == style) transform(it) else it })

    companion object {
        val durations = (30..150 step 5).toList()
        val tempos = (80..100 step 5).map { it / 100f }
        val breaks = 0..30 step 5
    }
}

@HiltViewModel
class SessionConfigViewModel @Inject constructor() : ViewModel() {
    private val state = MutableStateFlow(SessionConfigUiState())
    val uiState = state.asStateFlow()

    fun selectStyle(style: DanceStyle) = state.update { it.copy(style = style) }

    fun setBreak(seconds: Int) {
        if (seconds in SessionConfigUiState.breaks) state.update { it.copy(breakSeconds = seconds) }
    }

    fun setEnabled(dance: Dance, enabled: Boolean) =
        edit(dance) { it.copy(enabled = enabled) }

    fun setDuration(dance: Dance, seconds: Int) {
        if (seconds in SessionConfigUiState.durations) edit(dance) { it.copy(durationSeconds = seconds) }
    }

    fun setTempo(dance: Dance, tempo: Float) {
        if (tempo in SessionConfigUiState.tempos) edit(dance) { it.copy(tempo = tempo) }
    }

    fun syncDuration() = sync { current, first -> current.copy(durationSeconds = first.durationSeconds) }

    fun syncTempo() = sync { current, first -> current.copy(tempo = first.tempo) }

    private fun edit(dance: Dance, transform: (DanceConfig) -> DanceConfig) {
        state.update { ui ->
            ui.editDances { if (it.dance == dance) transform(it) else it }
        }
    }

    private fun sync(transform: (DanceConfig, DanceConfig) -> DanceConfig) {
        state.update { ui ->
            val first = ui.dances.firstOrNull { it.enabled } ?: return@update ui
            ui.editDances { if (it.enabled) transform(it, first) else it }
        }
    }
}
