package com.dawidjerka.staminaplayer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dawidjerka.staminaplayer.R
import com.dawidjerka.staminaplayer.playback.TrainingPhase
import kotlin.math.roundToInt

@Composable
fun TrainingScreen(
    state: TrainingUiState,
    onTogglePause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit
) {
    Surface(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
        ) {
            when (state) {
                TrainingUiState.Idle -> Unit
                TrainingUiState.Starting -> Text(stringResource(R.string.get_ready))
                TrainingUiState.AudioError -> {
                    Text(
                        stringResource(R.string.audio_failed),
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    Button(onClick = onExit) { Text(stringResource(R.string.back_to_setup)) }
                }
                TrainingUiState.Finished -> {
                    Text(
                        stringResource(R.string.training_finished),
                        style = MaterialTheme.typography.headlineLarge,
                        textAlign = TextAlign.Center
                    )
                    Button(onClick = onRestart, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.repeat_session))
                    }
                    OutlinedButton(onClick = onExit, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.back_to_setup))
                    }
                }
                is TrainingUiState.Running -> {
                    Countdown(state)
                    Button(onClick = onTogglePause, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(if (state.paused) R.string.resume else R.string.pause))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = onPrevious,
                            enabled = state.canGoBack,
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(R.string.previous)) }
                        OutlinedButton(onClick = onNext, modifier = Modifier.weight(1f)) {
                            Text(stringResource(if (state.nextDance == null) R.string.finish else R.string.next))
                        }
                    }
                    TextButton(onClick = onExit) {
                        Text(stringResource(R.string.stop), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun Countdown(state: TrainingUiState.Running) {
    val phase = state.phase
    val title = when (phase) {
        TrainingPhase.Intro -> R.string.get_ready
        is TrainingPhase.Break -> R.string.break_title
        is TrainingPhase.Dancing -> phase.config.dance.labelRes()
    }
    Text(
        if (state.paused) stringResource(R.string.paused)
        else stringResource(R.string.dance_position, state.danceNumber, state.danceCount),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
    )
    Text(stringResource(title), style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = if (state.paused) MaterialTheme.colorScheme.surfaceVariant
            else MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(
            modifier = Modifier.padding(vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                formatDuration(state.remainingSeconds),
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold
            )
            if (phase is TrainingPhase.Dancing) {
                Text(stringResource(R.string.training_tempo, (phase.config.tempo * 100).roundToInt()))
            }
        }
    }
    Text(
        state.nextDance?.let { stringResource(R.string.next_dance, stringResource(it.labelRes())) }
            ?: stringResource(R.string.last_dance),
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center
    )
}
