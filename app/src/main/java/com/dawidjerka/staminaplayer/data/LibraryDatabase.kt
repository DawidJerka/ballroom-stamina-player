package com.dawidjerka.staminaplayer.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.dawidjerka.staminaplayer.model.Dance
import kotlinx.coroutines.flow.Flow

@Entity
data class Track(@PrimaryKey val uri: String, val title: String, val dance: Dance? = null)

@Dao
interface LibraryDao {
    @Query("SELECT * FROM Track ORDER BY title COLLATE NOCASE, uri")
    fun observeTracks(): Flow<List<Track>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(track: Track)

    @Query("UPDATE Track SET dance = :dance WHERE uri = :uri")
    suspend fun setDance(uri: String, dance: Dance?)

    @Query("DELETE FROM Track WHERE uri = :uri")
    suspend fun remove(uri: String)
}

@Database(entities = [Track::class], version = 2, exportSchema = false)
abstract class LibraryDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE Track ADD COLUMN dance TEXT")
                // Version 1 allowed multiple assignments. Keep the last inserted one.
                db.execSQL("""
                    UPDATE Track SET dance = (
                        SELECT dance FROM TrackDance WHERE TrackDance.uri = Track.uri
                        ORDER BY rowid DESC LIMIT 1
                    )
                """)
                db.execSQL("DROP TABLE TrackDance")
            }
        }
    }
}
