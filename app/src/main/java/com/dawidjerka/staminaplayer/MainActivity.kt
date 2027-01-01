package com.dawidjerka.staminaplayer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dawidjerka.staminaplayer.ui.LibraryScreen
import com.dawidjerka.staminaplayer.ui.LibraryViewModel
import com.dawidjerka.staminaplayer.ui.SessionConfigScreen
import com.dawidjerka.staminaplayer.ui.SessionConfigViewModel
import com.dawidjerka.staminaplayer.ui.TrainingScreen
import com.dawidjerka.staminaplayer.ui.TrainingUiState
import com.dawidjerka.staminaplayer.ui.TrainingViewModel
import com.dawidjerka.staminaplayer.ui.theme.BallroomStaminaMusicPlayerTheme
import dagger.hilt.android.AndroidEntryPoint

private const val SETUP = "setup"
private const val LIBRARY = "library"
private const val TRAINING = "training"

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val music by viewModels<LibraryViewModel>()
    private val config by viewModels<SessionConfigViewModel>()
    private val training by viewModels<TrainingViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BallroomStaminaMusicPlayerTheme {
                val nav = rememberNavController()
                val entry by nav.currentBackStackEntryAsState()
                val state by training.uiState.collectAsStateWithLifecycle()
                val idle = state == TrainingUiState.Idle
                LaunchedEffect(entry, idle) {
                    val route = entry?.destination?.route ?: return@LaunchedEffect
                    if (!idle && route != TRAINING) {
                        nav.navigate(TRAINING) { launchSingleTop = true }
                    } else if (idle && route == TRAINING) {
                        nav.popBackStack(SETUP, false)
                    }
                }
                NavHost(navController = nav, startDestination = SETUP) {
                    composable(LIBRARY) {
                        val library by music.library.collectAsStateWithLifecycle()
                        val failures by music.importFailures.collectAsStateWithLifecycle()
                        LibraryScreen(
                            library = library,
                            importFailures = failures,
                            onImport = music::importFiles,
                            onAssign = music::setDance,
                            onRemove = music::remove,
                            onBack = { nav.popBackStack(SETUP, false) }
                        )
                    }
                    composable(SETUP) {
                        val state by config.uiState.collectAsStateWithLifecycle()
                        val library by music.library.collectAsStateWithLifecycle()
                        SessionConfigScreen(
                            library = library,
                            onLibrary = { nav.navigate(LIBRARY) { launchSingleTop = true } },
                            state = state,
                            onStyleChange = config::selectStyle,
                            onBreakChange = config::setBreak,
                            onEnabledChange = config::setEnabled,
                            onDurationChange = config::setDuration,
                            onTempoChange = config::setTempo,
                            onSyncDuration = config::syncDuration,
                            onSyncTempo = config::syncTempo,
                            onStartTraining = { plan, playlist ->
                                training.start(plan, playlist)
                            }
                        )
                    }
                    composable(TRAINING) {
                        BackHandler { training.stop() }
                        TrainingScreen(
                            state = state,
                            onTogglePause = training::togglePause,
                            onPrevious = training::previous,
                            onNext = training::next,
                            onRestart = training::restart,
                            onExit = training::stop
                        )
                    }
                }
            }
        }
    }
}
