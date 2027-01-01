package com.dawidjerka.staminaplayer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dawidjerka.staminaplayer.R
import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.DanceConfig
import com.dawidjerka.staminaplayer.model.DanceStyle
import com.dawidjerka.staminaplayer.model.MusicLibrary
import com.dawidjerka.staminaplayer.model.SessionConfig

@Composable
fun SessionConfigScreen(
    state: SessionConfigUiState,
    library: MusicLibrary,
    onLibrary: () -> Unit,
    onStyleChange: (DanceStyle) -> Unit,
    onBreakChange: (Int) -> Unit,
    onEnabledChange: (Dance, Boolean) -> Unit,
    onDurationChange: (Dance, Int) -> Unit,
    onTempoChange: (Dance, Float) -> Unit,
    onSyncDuration: () -> Unit,
    onSyncTempo: () -> Unit,
    onStartTraining: (SessionConfig, Map<Dance, String>?) -> Unit
) {
    var useLibrary by rememberSaveable { mutableStateOf(false) }
    val session = state.sessionOrNull()
    val missing = if (useLibrary && session != null) library.missing(session) else emptyList()
    var track by rememberSaveable { mutableStateOf<String?>(null) }
    var expanded by rememberSaveable(state.style) { mutableStateOf<Dance?>(null) }

    Scaffold(
        modifier = Modifier.safeDrawingPadding(),
        bottomBar = {
            Button(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                enabled = session != null && missing.isEmpty(),
                onClick = {
                    if (session != null) {
                        val playlist = if (useLibrary) library.playlist(session) else track?.let { uri ->
                            session.dances.associate { it.dance to uri }
                        }
                        onStartTraining(session, playlist)
                    }
                }
            ) { Text(stringResource(R.string.start_training)) }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)
        ) {
            item {
                Spacer(Modifier.height(20.dp))
                Text(stringResource(R.string.stamina), style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(20.dp))
                StyleSelector(state.style, onStyleChange)
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.use_library), Modifier.weight(1f))
                    Switch(checked = useLibrary, onCheckedChange = { useLibrary = it })
                }
                if (useLibrary) {
                    OutlinedButton(onClick = onLibrary) {
                        Text(stringResource(R.string.manage_tracks, library.tracks.size))
                    }
                    if (missing.isNotEmpty()) {
                        val names = missing.map { stringResource(it.labelRes()) }.joinToString()
                        Text(stringResource(R.string.missing_tracks, names), color = MaterialTheme.colorScheme.error)
                    }
                } else {
                    TrackPicker(track) { track = it }
                }
                Spacer(Modifier.height(20.dp))
                BreakSelector(state.breakSeconds, onBreakChange)
                Spacer(Modifier.height(28.dp))
                Text(stringResource(R.string.dances), style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
            }

            items(state.dances, key = { it.dance.name }) { config ->
                val dance = config.dance
                DanceRow(
                    config = config,
                    expanded = expanded == dance,
                    onRowClick = { expanded = if (expanded == dance) null else dance },
                    onEnabledChange = {
                        if (!it && expanded == dance) expanded = null
                        onEnabledChange(dance, it)
                    },
                    onDurationChange = { onDurationChange(dance, it) },
                    onTempoChange = { onTempoChange(dance, it) }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(onClick = onSyncDuration, enabled = state.canStart) {
                        Text(stringResource(R.string.sync_time))
                    }
                    OutlinedButton(onClick = onSyncTempo, enabled = state.canStart) {
                        Text(stringResource(R.string.sync_tempo))
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleSelector(selected: DanceStyle, onChange: (DanceStyle) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        DanceStyle.entries.forEach { style ->
            val label = when (style) {
                DanceStyle.STANDARD -> R.string.standard
                DanceStyle.LATIN -> R.string.latin
            }
            FilterChip(
                selected = selected == style,
                onClick = { onChange(style) },
                label = { Text(stringResource(label)) }
            )
        }
    }
}

@Composable
private fun BreakSelector(seconds: Int, onChange: (Int) -> Unit) {
    val range = SessionConfigUiState.breaks
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.break_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.between_dances), style = MaterialTheme.typography.bodySmall)
        }
        OutlinedButton(onClick = { onChange(seconds - range.step) }, enabled = seconds > range.first) {
            Text("-")
        }
        Text(stringResource(R.string.seconds, seconds), modifier = Modifier.padding(horizontal = 12.dp))
        OutlinedButton(onClick = { onChange(seconds + range.step) }, enabled = seconds < range.last) {
            Text("+")
        }
    }
}

internal fun Dance.labelRes() = when (this) {
    Dance.SLOW_WALTZ -> R.string.slow_waltz
    Dance.TANGO -> R.string.tango
    Dance.VIENNESE_WALTZ -> R.string.viennese_waltz
    Dance.SLOW_FOXTROT -> R.string.slow_foxtrot
    Dance.QUICKSTEP -> R.string.quickstep
    Dance.SAMBA -> R.string.samba
    Dance.CHA_CHA -> R.string.cha_cha
    Dance.RUMBA -> R.string.rumba
    Dance.PASO_DOBLE -> R.string.paso_doble
    Dance.JIVE -> R.string.jive
}

@Composable
private fun DanceRow(
    config: DanceConfig,
    expanded: Boolean,
    onRowClick: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onDurationChange: (Int) -> Unit,
    onTempoChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = config.enabled) {
                    onRowClick()
                }
                .padding(
                    vertical = 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Checkbox(
                checked = config.enabled,
                onCheckedChange = onEnabledChange
            )

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = stringResource(config.dance.labelRes()),
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = formatDuration(
                        config.durationSeconds
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "${(config.tempo * 100).toInt()}%",
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = if (expanded) "  \u25B2" else "  \u25BC",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        if (expanded && config.enabled) {

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Text(
                            text = stringResource(R.string.duration),
                            style = MaterialTheme.typography.labelLarge
                        )

                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        WheelPicker(
                            items = SessionConfigUiState.durations,
                            selectedItem = config.durationSeconds,
                            onItemSelected = onDurationChange,
                            itemLabel = {
                                formatDuration(it)
                            }
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Text(
                            text = stringResource(R.string.tempo),
                            style = MaterialTheme.typography.labelLarge
                        )

                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        WheelPicker(
                            items = SessionConfigUiState.tempos,
                            selectedItem = config.tempo,
                            onItemSelected = onTempoChange,
                            itemLabel = {
                                "${(it * 100).toInt()}%"
                            }
                        )
                    }
                }
            }

            Spacer(
                modifier = Modifier.height(8.dp)
            )
        }

        HorizontalDivider()
    }
}

internal fun formatDuration(
    seconds: Int
): String {

    val minutes = seconds / 60
    val remainingSeconds = seconds % 60

    return "%d:%02d".format(
        minutes,
        remainingSeconds
    )
}
