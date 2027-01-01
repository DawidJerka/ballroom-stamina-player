package com.dawidjerka.staminaplayer.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dawidjerka.staminaplayer.data.LibraryRepository
import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.MusicLibrary
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: LibraryRepository
) : ViewModel() {
    val library = repository.library.stateIn(viewModelScope, SharingStarted.Eagerly, MusicLibrary(emptyList()))
    private val failures = MutableStateFlow(0)
    val importFailures = failures.asStateFlow()

    fun importFiles(files: List<String>) {
        viewModelScope.launch { failures.value = repository.importFiles(files) }
    }

    fun setDance(uri: String, dance: Dance?) {
        viewModelScope.launch { repository.setDance(uri, dance) }
    }

    fun remove(uri: String) {
        viewModelScope.launch { repository.remove(uri) }
    }
}
