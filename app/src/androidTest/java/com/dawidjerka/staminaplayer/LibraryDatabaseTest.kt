package com.dawidjerka.staminaplayer

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dawidjerka.staminaplayer.data.LibraryDatabase
import com.dawidjerka.staminaplayer.data.Track
import com.dawidjerka.staminaplayer.model.Dance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibraryDatabaseTest {
    @Test
    fun reimportPreservesAssignmentsAndRemovalClearsThem() = runBlocking {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, LibraryDatabase::class.java).build()
        try {
            val dao = database.libraryDao()
            val track = Track("content://library/1", "Round one")
            dao.add(track)
            assertNull(dao.observeTracks().first().single().dance)
            dao.setDance(track.uri, Dance.TANGO)
            assertEquals(Dance.TANGO, dao.observeTracks().first().single().dance)
            dao.setDance(track.uri, Dance.QUICKSTEP)
            dao.add(track)
            assertEquals(Dance.QUICKSTEP, dao.observeTracks().first().single().dance)
            dao.setDance(track.uri, null)
            assertNull(dao.observeTracks().first().single().dance)
            dao.setDance(track.uri, Dance.TANGO)
            dao.remove(track.uri)
            dao.add(track)
            assertNull(dao.observeTracks().first().single().dance)
        } finally {
            database.close()
        }
    }
}
