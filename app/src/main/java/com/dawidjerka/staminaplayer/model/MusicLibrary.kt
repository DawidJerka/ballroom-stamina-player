package com.dawidjerka.staminaplayer.model

import kotlin.random.Random

data class LibraryTrack(val uri: String, val title: String, val dance: Dance? = null)

class MusicLibrary(val tracks: List<LibraryTrack>) {
    init {
        require(tracks.distinctBy { it.uri }.size == tracks.size) { "Duplicate track URI" }
    }

    private val byDance = tracks.groupBy({ it.dance }, { it.uri })

    fun missing(config: SessionConfig): List<Dance> =
        config.dances.filter { it.enabled && it.dance !in byDance }.map { it.dance }

    fun playlist(config: SessionConfig, random: Random = Random.Default): Map<Dance, String> {
        require(missing(config).isEmpty())
        return config.dances.filter { it.enabled }.associate {
            it.dance to byDance.getValue(it.dance).random(random)
        }
    }
}
