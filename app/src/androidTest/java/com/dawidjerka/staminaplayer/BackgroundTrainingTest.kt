package com.dawidjerka.staminaplayer

import android.net.Uri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.DanceConfig
import com.dawidjerka.staminaplayer.model.DanceStyle
import com.dawidjerka.staminaplayer.model.SessionConfig
import com.dawidjerka.staminaplayer.playback.TrainingPhase
import com.dawidjerka.staminaplayer.ui.TrainingUiState
import com.dawidjerka.staminaplayer.ui.TrainingViewModel
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackgroundTrainingTest {
    @Test
    fun stoppedActivityDoesNotPauseIntroDanceOrBreak() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val files = mutableListOf<File>()
        try {
            // One second of silent mono PCM exercises the real decoder without audible test sounds.
            val sample = ByteBuffer.allocate(16044).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray()).putInt(16036).put("WAVEfmt ".toByteArray()).putInt(16)
                putShort(1).putShort(1).putInt(8000).putInt(16000).putShort(2).putShort(16)
                put("data".toByteArray()).putInt(16000)
            }.array()
            val dances = listOf(Dance.SLOW_WALTZ, Dance.TANGO).map { DanceConfig(it, durationSeconds = 3) }
            val config = SessionConfig(DanceStyle.STANDARD, dances, breakDurationSeconds = 2)
            val playlist = dances.associate { config ->
                val file = File.createTempFile("training", ".wav", instrumentation.targetContext.cacheDir)
                files += file
                file.writeBytes(sample)
                config.dance to Uri.fromFile(file).toString()
            }
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                lateinit var vm: TrainingViewModel
                scenario.onActivity { activity ->
                    vm = ViewModelProvider(activity)[TrainingViewModel::class.java]
                    vm.start(config, playlist)
                }
                try {
                    runBlocking {
                        withTimeout(20_000) {
                            vm.uiState.first { it is TrainingUiState.Running }
                            scenario.moveToState(Lifecycle.State.CREATED)
                            val second = vm.uiState.first {
                                it is TrainingUiState.Running && it.phase == TrainingPhase.Dancing(dances.last())
                            } as TrainingUiState.Running
                            assertFalse(second.paused)
                            vm.uiState.first { it == TrainingUiState.Finished }
                        }
                    }
                } finally {
                    instrumentation.runOnMainSync { vm.stop() }
                }
            }
        } finally {
            files.forEach { it.delete() }
        }
    }
}
