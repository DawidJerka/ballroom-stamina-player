package com.dawidjerka.staminaplayer.data

import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.MusicLibrary
import kotlinx.coroutines.flow.Flow

interface LibraryRepository {
    val library: Flow<MusicLibrary>
    suspend fun importFiles(files: List<String>): Int
    suspend fun setDance(uri: String, dance: Dance?)
    suspend fun remove(uri: String)
}
