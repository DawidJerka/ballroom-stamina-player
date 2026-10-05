package com.dawidjerka.staminaplayer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.DanceConfig
import com.dawidjerka.staminaplayer.model.DanceStyle
import com.dawidjerka.staminaplayer.model.SessionConfig

private val standardDances = listOf(
    Dance("Slow Waltz"),
    Dance("Tango"),
    Dance("Viennese Waltz"),
    Dance("Slow Foxtrot"),
    Dance("Quickstep")
)

private val latinDances = listOf(
    Dance("Cha Cha"),
    Dance("Samba"),
    Dance("Rumba"),
    Dance("Paso Doble"),
    Dance("Jive")
)

@Composable
fun SessionConfigScreen(
    onStartTraining: (SessionConfig) -> Unit
) {
    var selectedStyle by remember {
        mutableStateOf(DanceStyle.STANDARD)
    }

    var breakDuration by remember {
        mutableIntStateOf(15)
    }

    var expandedDanceIndex by remember {
        mutableStateOf<Int?>(null)
    }

    val danceConfigs = remember {
        mutableStateListOf<DanceConfig>().apply {
            addAll(
                standardDances.map {
                    DanceConfig(
                        dance = it,
                        enabled = true,
                        durationSeconds = 90,
                        tempo = 1.0f
                    )
                }
            )
        }
    }

    fun loadStyle(style: DanceStyle) {
        selectedStyle = style
        expandedDanceIndex = null

        val dances = when (style) {
            DanceStyle.STANDARD -> standardDances
            DanceStyle.LATIN -> latinDances
        }

        danceConfigs.clear()

        danceConfigs.addAll(
            dances.map {
                DanceConfig(
                    dance = it,
                    enabled = true,
                    durationSeconds = 90,
                    tempo = 1.0f
                )
            }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 20.dp,
                    bottom = 88.dp
                )
        ) {

            item {
                Text(
                    text = "Stamina",
                    style = MaterialTheme.typography.headlineLarge
                )

                Spacer(
                    modifier = Modifier.height(20.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    FilterChip(
                        selected = selectedStyle == DanceStyle.STANDARD,
                        onClick = {
                            loadStyle(DanceStyle.STANDARD)
                        },
                        label = {
                            Text("Standard")
                        }
                    )

                    FilterChip(
                        selected = selectedStyle == DanceStyle.LATIN,
                        onClick = {
                            loadStyle(DanceStyle.LATIN)
                        },
                        label = {
                            Text("Latin")
                        }
                    )
                }

                Spacer(
                    modifier = Modifier.height(24.dp)
                )
            }

            item {
                BreakSelector(
                    breakDuration = breakDuration,
                    onBreakDurationChange = {
                        breakDuration = it
                    }
                )

                Spacer(
                    modifier = Modifier.height(28.dp)
                )
            }

            item {
                Text(
                    text = "Dances",
                    style = MaterialTheme.typography.headlineSmall
                )

                Spacer(
                    modifier = Modifier.height(8.dp)
                )
            }

            itemsIndexed(
                items = danceConfigs
            ) { index, config ->

                DanceRow(
                    config = config,
                    expanded = expandedDanceIndex == index,

                    onRowClick = {
                        expandedDanceIndex =
                            if (expandedDanceIndex == index) {
                                null
                            } else {
                                index
                            }
                    },

                    onEnabledChange = { enabled ->
                        danceConfigs[index] =
                            config.copy(
                                enabled = enabled
                            )
                    },

                    onDurationChange = { duration ->
                        danceConfigs[index] =
                            config.copy(
                                durationSeconds = duration
                            )
                    },

                    onTempoChange = { tempo ->
                        danceConfigs[index] =
                            config.copy(
                                tempo = tempo
                            )
                    }
                )
            }

            item {
                Spacer(
                    modifier = Modifier.height(24.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = {
                            val firstEnabled =
                                danceConfigs.firstOrNull {
                                    it.enabled
                                } ?: return@OutlinedButton

                            val duration =
                                firstEnabled.durationSeconds

                            danceConfigs.indices.forEach { index ->
                                if (danceConfigs[index].enabled) {
                                    danceConfigs[index] =
                                        danceConfigs[index].copy(
                                            durationSeconds = duration
                                        )
                                }
                            }
                        }
                    ) {
                        Text("Sync time")
                    }

                    OutlinedButton(
                        onClick = {
                            val firstEnabled =
                                danceConfigs.firstOrNull {
                                    it.enabled
                                } ?: return@OutlinedButton

                            val tempo =
                                firstEnabled.tempo

                            danceConfigs.indices.forEach { index ->
                                if (danceConfigs[index].enabled) {
                                    danceConfigs[index] =
                                        danceConfigs[index].copy(
                                            tempo = tempo
                                        )
                                }
                            }
                        }
                    ) {
                        Text("Sync tempo")
                    }
                }
            }
        }

        Button(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(20.dp),

            onClick = {
                onStartTraining(
                    SessionConfig(
                        style = selectedStyle,
                        dances = danceConfigs.toList(),
                        breakDurationSeconds = breakDuration
                    )
                )
            }
        ) {
            Text("Start training")
        }
    }
}

@Composable
private fun BreakSelector(
    breakDuration: Int,
    onBreakDurationChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {

        Column {
            Text(
                text = "Break",
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "Between dances",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            OutlinedButton(
                onClick = {
                    onBreakDurationChange(
                        (breakDuration - 5)
                            .coerceAtLeast(0)
                    )
                }
            ) {
                Text("-")
            }

            Text(
                text = "$breakDuration s",
                style = MaterialTheme.typography.titleMedium
            )

            OutlinedButton(
                onClick = {
                    onBreakDurationChange(
                        (breakDuration + 5)
                            .coerceAtMost(30)
                    )
                }
            ) {
                Text("+")
            }
        }
    }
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
                .clickable {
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
                    text = config.dance.name,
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
                text = if (expanded) "  ▲" else "  ▼",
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
                            text = "Duration",
                            style = MaterialTheme.typography.labelLarge
                        )

                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        WheelPicker(
                            items = (30..150 step 5).toList(),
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
                            text = "Tempo",
                            style = MaterialTheme.typography.labelLarge
                        )

                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        WheelPicker(
                            items = listOf(
                                0.80f,
                                0.85f,
                                0.90f,
                                0.95f,
                                1.00f
                            ),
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

private fun formatDuration(
    seconds: Int
): String {

    val minutes = seconds / 60
    val remainingSeconds = seconds % 60

    return "%d:%02d".format(
        minutes,
        remainingSeconds
    )
}