package com.dawidjerka.staminaplayer.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.dawidjerka.staminaplayer.data.LibraryDatabase
import com.dawidjerka.staminaplayer.data.LibraryRepository
import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.MusicLibrary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val database = Room.databaseBuilder(application, LibraryDatabase::class.java, "library.db")
        .addMigrations(LibraryDatabase.MIGRATION_1_2)
        .build()
    private val repository = LibraryRepository(database.libraryDao(), application.contentResolver)
    val library = repository.library.stateIn(viewModelScope, SharingStarted.Eagerly, MusicLibrary(emptyList()))
    private val failures = MutableStateFlow(0)
    val importFailures = failures.asStateFlow()

    fun importFiles(files: List<Uri>) {
        viewModelScope.launch { failures.value = repository.importFiles(files) }
    }

    fun setDance(uri: String, dance: Dance?) {
        viewModelScope.launch { repository.setDance(uri, dance) }
    }

    fun remove(uri: String) {
        viewModelScope.launch { repository.remove(uri) }
    }

    override fun onCleared() = database.close()
}
