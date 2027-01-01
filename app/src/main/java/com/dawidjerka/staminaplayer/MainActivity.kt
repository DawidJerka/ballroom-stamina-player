package com.dawidjerka.staminaplayer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dawidjerka.staminaplayer.ui.SessionConfigScreen
import com.dawidjerka.staminaplayer.ui.SessionConfigViewModel
import com.dawidjerka.staminaplayer.ui.theme.BallroomStaminaMusicPlayerTheme

class MainActivity : ComponentActivity() {
    private val viewModel by viewModels<SessionConfigViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BallroomStaminaMusicPlayerTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                SessionConfigScreen(
                    state = state,
                    onStyleChange = viewModel::selectStyle,
                    onBreakChange = viewModel::setBreak,
                    onEnabledChange = viewModel::setEnabled,
                    onDurationChange = viewModel::setDuration,
                    onTempoChange = viewModel::setTempo,
                    onSyncDuration = viewModel::syncDuration,
                    onSyncTempo = viewModel::syncTempo,
                    onStartTraining = { config -> println(config) }
                )
            }
        }
    }
}
