package com.dawidjerka.staminaplayer.model

enum class DanceStyle {
    STANDARD,
    LATIN
}

data class DanceConfig(
    val dance: Dance,
    val enabled: Boolean = true,
    val durationSeconds: Int = 90,
    val tempo: Float = 1.0f
)

data class SessionConfig(
    val style: DanceStyle,
    val dances: List<DanceConfig>,
    val breakDurationSeconds: Int = 15
)