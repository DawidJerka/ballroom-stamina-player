package com.dawidjerka.staminaplayer.data

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.LibraryTrack
import com.dawidjerka.staminaplayer.model.MusicLibrary
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoomLibraryRepository @Inject constructor(
    private val dao: LibraryDao,
    private val resolver: ContentResolver
) : LibraryRepository {
    override val library = dao.observeTracks().map { rows ->
        MusicLibrary(rows.map { LibraryTrack(it.uri, it.title, it.dance) })
    }

    override suspend fun importFiles(files: List<String>): Int = withContext(Dispatchers.IO) {
        var failed = 0
        for (file in files.distinct()) {
            val uri = Uri.parse(file)
            val track = try {
                val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { if (it.moveToFirst()) it.getString(0) else null }
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                Track(uri.toString(), name ?: uri.lastPathSegment ?: uri.toString())
            } catch (_: SecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
            if (track == null) failed++ else dao.add(track)
        }
        failed
    }

    override suspend fun setDance(uri: String, dance: Dance?) {
        dao.setDance(uri, dance)
    }

    override suspend fun remove(uri: String) = withContext(Dispatchers.IO) {
        dao.remove(uri)
        try {
            resolver.releasePersistableUriPermission(Uri.parse(uri), Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) {
            // Access may already have been revoked by the document provider.
        }
    }
}
