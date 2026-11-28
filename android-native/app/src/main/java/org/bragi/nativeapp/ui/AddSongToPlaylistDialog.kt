package org.bragi.nativeapp.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.bragi.nativeapp.MusicViewModel
import org.bragi.nativeapp.library.NativePlaylist
import org.bragi.nativeapp.library.Track

@Composable
internal fun AddSongToPlaylistDialog(song: Track, model: MusicViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var playlists by remember(song.id) { mutableStateOf<List<NativePlaylist>>(emptyList()) }
    var loading by remember(song.id) { mutableStateOf(true) }
    var busy by remember(song.id) { mutableStateOf(false) }
    var error by remember(song.id) { mutableStateOf<String?>(null) }
    var attempt by remember(song.id) { mutableIntStateOf(0) }
    LaunchedEffect(song.id, attempt) {
        loading = true; error = null
        try { playlists = model.playlists().filterNot { it.readOnly } }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = e.message ?: "Couldn’t load playlists." }
        finally { loading = false }
    }
    BragiDialog(onDismissRequest = { if (!busy) onDismiss() }, title = { Text("Add to playlist") }, text = {
        Column {
            Text(song.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(12.dp))
            when {
                loading -> CircularProgressIndicator(Modifier.size(28.dp))
                error != null -> {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { attempt++ }) { Text("Retry") }
                }
                playlists.isEmpty() -> Text("No editable playlists yet. Create one from the Playlists page.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(playlists, key = { it.id }) { playlist ->
                        Column(Modifier.fillMaxWidth().clickable(enabled = !busy) {
                            scope.launch {
                                busy = true; error = null
                                try {
                                    model.addPlaylistSong(playlist.id, song.id)
                                    Toast.makeText(context, "Added to ${playlist.name}", Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                } catch (e: CancellationException) { throw e }
                                catch (e: Exception) { error = e.message ?: "Couldn’t add song to playlist." }
                                finally { busy = false }
                            }
                        }.padding(vertical = 12.dp)) {
                            Text(playlist.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${playlist.count} songs", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }, confirmButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") } })
}
