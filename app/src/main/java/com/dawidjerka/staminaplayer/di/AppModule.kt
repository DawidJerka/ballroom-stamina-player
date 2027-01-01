package com.dawidjerka.staminaplayer.di

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.room.Room
import com.dawidjerka.staminaplayer.data.LibraryDao
import com.dawidjerka.staminaplayer.data.LibraryDatabase
import com.dawidjerka.staminaplayer.data.LibraryRepository
import com.dawidjerka.staminaplayer.data.RoomLibraryRepository
import com.dawidjerka.staminaplayer.playback.MonotonicClock
import com.dawidjerka.staminaplayer.playback.PlaybackService
import com.dawidjerka.staminaplayer.playback.TrainingServiceLauncher
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {
    @Binds
    @Singleton
    abstract fun libraryRepository(repository: RoomLibraryRepository): LibraryRepository

    companion object {
        @Provides
        @Singleton
        fun database(@ApplicationContext context: Context): LibraryDatabase =
            Room.databaseBuilder(context, LibraryDatabase::class.java, "library.db")
                .addMigrations(LibraryDatabase.MIGRATION_1_2)
                .build()

        @Provides
        fun libraryDao(database: LibraryDatabase): LibraryDao = database.libraryDao()

        @Provides
        fun contentResolver(@ApplicationContext context: Context): ContentResolver =
            context.contentResolver

        @Provides
        fun serviceLauncher(@ApplicationContext context: Context): TrainingServiceLauncher =
            TrainingServiceLauncher {
                ContextCompat.startForegroundService(context, Intent(context, PlaybackService::class.java))
            }

        @Provides
        fun clock(): MonotonicClock = MonotonicClock { SystemClock.elapsedRealtime() }
    }
}
