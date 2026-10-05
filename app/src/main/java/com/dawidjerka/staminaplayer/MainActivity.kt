package com.dawidjerka.staminaplayer

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {

            val player = remember {
                ExoPlayer.Builder(this).build()
            }

            var speed by remember {
                mutableFloatStateOf(1.0f)
            }

            var isPlaying by remember {
                mutableStateOf(false)
            }

            var selectedAudioUri by remember {
                mutableStateOf<Uri?>(null)
            }

            val audioPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->

                if (uri != null) {

                    selectedAudioUri = uri

                    player.stop()
                    player.clearMediaItems()

                    isPlaying = false
                }
            }

            DisposableEffect(Unit) {
                onDispose {
                    player.release()
                }
            }

            StaminaPocScreen(
                speed = speed,
                isPlaying = isPlaying,
                selectedAudioUri = selectedAudioUri,

                onChooseFile = {
                    audioPicker.launch(
                        arrayOf("audio/*")
                    )
                },

                onPlay = {

                    val uri = selectedAudioUri
                        ?: return@StaminaPocScreen

                    if (player.mediaItemCount == 0) {

                        val mediaItem =
                            MediaItem.fromUri(uri)

                        player.setMediaItem(mediaItem)

                        player.prepare()
                    }

                    player.play()

                    isPlaying = true
                },

                onPause = {

                    player.pause()

                    isPlaying = false
                },

                onSpeedChange = { newSpeed ->

                    val roundedSpeed =
                        (newSpeed * 20).toInt() / 20f

                    speed = roundedSpeed

                    player.playbackParameters =
                        PlaybackParameters(
                            roundedSpeed,
                            1.0f
                        )
                }
            )
        }
    }
}

@Composable
fun StaminaPocScreen(
    speed: Float,
    isPlaying: Boolean,
    selectedAudioUri: Uri?,
    onChooseFile: () -> Unit,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onSpeedChange: (Float) -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),

        horizontalAlignment =
            Alignment.CenterHorizontally,

        verticalArrangement =
            Arrangement.Center
    ) {

        Text(
            text = "Stamina Player POC",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(
            modifier = Modifier.height(32.dp)
        )

        Button(
            onClick = onChooseFile
        ) {
            Text(
                text = "Choose local audio"
            )
        }

        Spacer(
            modifier = Modifier.height(16.dp)
        )

        Text(
            text = if (selectedAudioUri != null) {
                "Audio selected"
            } else {
                "No audio selected"
            }
        )

        Spacer(
            modifier = Modifier.height(32.dp)
        )

        Button(
            onClick = {

                if (isPlaying) {
                    onPause()
                } else {
                    onPlay()
                }
            },

            enabled = selectedAudioUri != null
        ) {

            Text(
                text = if (isPlaying) {
                    "Pause"
                } else {
                    "Play"
                }
            )
        }

        Spacer(
            modifier = Modifier.height(32.dp)
        )

        Text(
            text = "Tempo: ${(speed * 100).toInt()}%"
        )

        Spacer(
            modifier = Modifier.height(16.dp)
        )

        Slider(
            value = speed,

            onValueChange = { newSpeed ->
                onSpeedChange(newSpeed)
            },

            valueRange = 0.7f..1.1f,

            steps = 7
        )

        Spacer(
            modifier = Modifier.height(8.dp)
        )

        Text(
            text = "Range: 70% - 110%"
        )
    }
}