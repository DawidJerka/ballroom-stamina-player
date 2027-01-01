package com.dawidjerka.staminaplayer.playback

import com.dawidjerka.staminaplayer.model.Dance

/** A fixed playlist for one training session. All calls run on the main thread. */
interface MusicPlayer {
    fun prepare(onError: () -> Unit, onInterrupted: () -> Unit)
    fun rewind(dance: Dance, tempo: Float)
    fun play()
    fun pause()
    fun stop()
    fun release()
}

fun interface MusicPlayerFactory {
    fun create(playlist: Map<Dance, String>): MusicPlayer
}
