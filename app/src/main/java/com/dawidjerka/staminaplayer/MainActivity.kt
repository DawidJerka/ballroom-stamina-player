package com.dawidjerka.staminaplayer

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dawidjerka.staminaplayer.playback.ExoMusicPlayer
import com.dawidjerka.staminaplayer.ui.SessionConfigScreen
import com.dawidjerka.staminaplayer.ui.SessionConfigViewModel
import com.dawidjerka.staminaplayer.ui.TrainingScreen
import com.dawidjerka.staminaplayer.ui.TrainingUiState
import com.dawidjerka.staminaplayer.ui.TrainingViewModel
import com.dawidjerka.staminaplayer.ui.theme.BallroomStaminaMusicPlayerTheme

private const val SETUP = "setup"
private const val TRAINING = "training"

class MainActivity : ComponentActivity() {
    private val config by viewModels<SessionConfigViewModel>()
    private val training by viewModels<TrainingViewModel>()

    override fun onStop() {
        if (!isChangingConfigurations) training.pause()
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BallroomStaminaMusicPlayerTheme {
                val nav = rememberNavController()
                val entry by nav.currentBackStackEntryAsState()
                LaunchedEffect(entry) {
                    when (entry?.destination?.route) {
                        SETUP -> training.stop()
                        // After process death navigation may restore without a live timer.
                        TRAINING -> if (training.uiState.value == TrainingUiState.Idle) {
                            nav.popBackStack(SETUP, false)
                        }
                    }
                }
                NavHost(navController = nav, startDestination = SETUP) {
                    composable(SETUP) {
                        val state by config.uiState.collectAsStateWithLifecycle()
                        SessionConfigScreen(
                            state = state,
                            onStyleChange = config::selectStyle,
                            onBreakChange = config::setBreak,
                            onEnabledChange = config::setEnabled,
                            onDurationChange = config::setDuration,
                            onTempoChange = config::setTempo,
                            onSyncDuration = config::syncDuration,
                            onSyncTempo = config::syncTempo,
                            onStartTraining = { plan, track ->
                                val factory = track?.let { uri ->
                                    { ExoMusicPlayer(applicationContext, Uri.parse(uri)) }
                                }
                                training.start(plan, factory)
                                nav.navigate(TRAINING) { launchSingleTop = true }
                            }
                        )
                    }
                    composable(TRAINING) {
                        val state by training.uiState.collectAsStateWithLifecycle()
                        TrainingScreen(
                            state = state,
                            onTogglePause = training::togglePause,
                            onPrevious = training::previous,
                            onNext = training::next,
                            onRestart = training::restart,
                            onExit = { nav.popBackStack(SETUP, false) }
                        )
                    }
                }
            }
        }
    }
}
