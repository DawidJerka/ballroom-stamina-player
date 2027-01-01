package com.dawidjerka.staminaplayer.ui

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dawidjerka.staminaplayer.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun TrackPicker(track: String?, onSelect: (String?) -> Unit) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onSelect(uri.toString())
    }
    val resolver = LocalContext.current.contentResolver
    val name by produceState<String?>(null, track) {
        value = null
        if (track != null) {
            value = withContext(Dispatchers.IO) {
                try {
                    val columns = arrayOf(OpenableColumns.DISPLAY_NAME)
                    resolver.query(Uri.parse(track), columns, null, null, null)?.use {
                        if (it.moveToFirst()) it.getString(0) else null
                    }
                } catch (_: SecurityException) {
                    null
                } catch (_: IllegalArgumentException) {
                    null
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = if (track == null) stringResource(R.string.no_track)
                else name ?: stringResource(R.string.selected_track),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { picker.launch(arrayOf("audio/*")) }) {
                Text(stringResource(if (track == null) R.string.select_track else R.string.replace_track))
            }
            if (track != null) {
                TextButton(onClick = { onSelect(null) }) { Text(stringResource(R.string.remove_track)) }
            }
        }
    }
}
