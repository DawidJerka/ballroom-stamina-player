package com.dawidjerka.staminaplayer

import androidx.lifecycle.viewModelScope
import com.dawidjerka.staminaplayer.data.LibraryRepository
import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.LibraryTrack
import com.dawidjerka.staminaplayer.model.MusicLibrary
import com.dawidjerka.staminaplayer.ui.LibraryViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {
    private val repository = FakeLibraryRepository()
    private lateinit var vm: LibraryViewModel
    private val track = LibraryTrack("content://audio/7", "Tango")

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = LibraryViewModel(repository)
    }

    @After
    fun cleanup() {
        vm.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `library follows repository changes`() {
        assertTrue(vm.library.value.tracks.isEmpty())
        repository.library.value = MusicLibrary(listOf(track))
        assertEquals(listOf(track), vm.library.value.tracks)
        repository.library.value = MusicLibrary(emptyList())
        assertTrue(vm.library.value.tracks.isEmpty())
    }

    @Test
    fun `successful import clears previous failures`() {
        repository.failed = 1
        vm.importFiles(listOf(track.uri, "unavailable"))
        assertEquals(listOf(track.uri, "unavailable"), repository.imported)
        assertEquals(1, vm.importFailures.value)
        repository.failed = 0
        vm.importFiles(listOf(track.uri))
        assertEquals(0, vm.importFailures.value)
    }

    @Test
    fun `assigning clearing and removing target the selected URI`() {
        vm.setDance(track.uri, Dance.TANGO)
        vm.setDance(track.uri, null)
        vm.remove(track.uri)
        assertEquals(listOf(track.uri to Dance.TANGO, track.uri to null), repository.assignments)
        assertEquals(track.uri, repository.removed)
    }

    private class FakeLibraryRepository : LibraryRepository {
        override val library = MutableStateFlow(MusicLibrary(emptyList()))
        var failed = 0
        var imported = emptyList<String>()
        val assignments = mutableListOf<Pair<String, Dance?>>()
        var removed: String? = null

        override suspend fun importFiles(files: List<String>): Int {
            imported = files
            return failed
        }

        override suspend fun setDance(uri: String, dance: Dance?) {
            assignments += uri to dance
        }

        override suspend fun remove(uri: String) {
            removed = uri
        }
    }
}
