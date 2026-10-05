package com.dawidjerka.staminaplayer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.dawidjerka.staminaplayer.ui.SessionConfigScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SessionConfigScreen(
                onStartTraining = { config ->
                    println(config)
                }
            )
        }
    }
}