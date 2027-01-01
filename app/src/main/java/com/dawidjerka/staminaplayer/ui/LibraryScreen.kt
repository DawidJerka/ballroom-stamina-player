package com.dawidjerka.staminaplayer.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.RadioButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.dawidjerka.staminaplayer.R
import com.dawidjerka.staminaplayer.model.Dance
import com.dawidjerka.staminaplayer.model.MusicLibrary

@Composable
fun LibraryScreen(
    library: MusicLibrary,
    importFailures: Int,
    onImport: (List<String>) -> Unit,
    onAssign: (String, Dance?) -> Unit,
    onRemove: (String) -> Unit,
    onBack: () -> Unit
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) {
        if (it.isNotEmpty()) onImport(it.map { uri -> uri.toString() })
    }
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    val tracks = library.tracks.filter { it.title.contains(query.trim(), ignoreCase = true) }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().padding(horizontal = 20.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onBack) { Text(stringResource(R.string.back_to_setup)) }
                Button(onClick = { picker.launch(arrayOf("audio/*")) }) {
                    Text(stringResource(R.string.import_audio))
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text(stringResource(R.string.library), style = MaterialTheme.typography.headlineLarge)
                    Text(stringResource(R.string.library_hint), modifier = Modifier.padding(vertical = 12.dp))
                    if (importFailures > 0) {
                        Text(stringResource(R.string.import_failed, importFailures), color = MaterialTheme.colorScheme.error)
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(stringResource(R.string.search_tracks)) }
                    )
                }
                if (tracks.isEmpty()) {
                    item { Text(stringResource(if (library.tracks.isEmpty()) R.string.empty_library else R.string.no_results)) }
                }
                items(tracks, key = { it.uri }) { track ->
                    val open = expanded == track.uri
                    Column(Modifier.fillMaxWidth().clickable {
                        expanded = if (open) null else track.uri
                    }.padding(vertical = 12.dp)) {
                        Text(track.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(track.dance?.labelRes() ?: R.string.unassigned),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (open) {
                        Column(Modifier.selectableGroup()) {
                            (listOf(null) + Dance.entries).forEach { dance ->
                                val selected = dance == track.dance
                                Row(
                                    Modifier.fillMaxWidth().selectable(
                                        selected = selected,
                                        role = Role.RadioButton,
                                        onClick = { onAssign(track.uri, dance) }
                                    ).padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected, onClick = null, modifier = Modifier.padding(horizontal = 12.dp))
                                    Text(stringResource(dance?.labelRes() ?: R.string.unassigned))
                                }
                            }
                        }
                        TextButton(onClick = { removing = track.uri }) {
                            Text(stringResource(R.string.remove_library), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    removing?.let { uri ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(stringResource(R.string.remove_library)) },
            text = { Text(stringResource(R.string.keep_original)) },
            confirmButton = {
                TextButton(onClick = {
                    onRemove(uri)
                    expanded = null
                    removing = null
                }) { Text(stringResource(R.string.remove_track)) }
            },
            dismissButton = {
                TextButton(onClick = { removing = null }) { Text(stringResource(android.R.string.cancel)) }
            }
        )
    }
}
