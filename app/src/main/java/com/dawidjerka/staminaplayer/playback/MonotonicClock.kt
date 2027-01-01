package com.dawidjerka.staminaplayer.playback

fun interface MonotonicClock {
    fun nowMillis(): Long
}
