package com.dawidjerka.staminaplayer.playback

/** One track for the lifetime of a training session. All calls run on the main thread. */
interface MusicPlayer {
    fun prepare(onError: () -> Unit, onInterrupted: () -> Unit)
    fun rewind(tempo: Float)
    fun play()
    fun pause()
    fun stop()
    fun release()
}
