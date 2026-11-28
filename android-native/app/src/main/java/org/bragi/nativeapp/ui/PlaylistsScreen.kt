package org.bragi.nativeapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.bragi.nativeapp.MusicViewModel
import org.bragi.nativeapp.library.NativePlaylist
import org.bragi.nativeapp.library.Track
import org.bragi.nativeapp.library.matching

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsScreen(model: MusicViewModel, source: String, library: List<Track>, connected: Boolean,
    currentTrackId: String?, topSpace: Dp, selected: NativePlaylist?, onSelect: (NativePlaylist?) -> Unit,
    onTracks: (List<Track>) -> Unit) {
    val scope = rememberCoroutineScope()
    var playlists by remember(source) { mutableStateOf<List<NativePlaylist>>(emptyList()) }
    var ids by remember(source) { mutableStateOf<List<String>>(emptyList()) }
    var loadedId by remember(source) { mutableStateOf<String?>(null) }
    var loading by remember(source) { mutableStateOf(true) }
    var busy by remember(source) { mutableStateOf(false) }
    var error by remember(source) { mutableStateOf<String?>(null) }
    var nameDialog by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var managing by remember { mutableStateOf<NativePlaylist?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var addSongs by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var revision by remember(source) { mutableIntStateOf(0) }
    LaunchedEffect(source, revision, selected?.id) {
        loading = true; error = null; onTracks(emptyList())
        try {
            playlists = model.playlists()
            val current = selected
            if (current != null) {
                val updated = playlists.firstOrNull { it.id == current.id }
                if (updated == null) { onSelect(null); ids = emptyList(); loadedId = null }
                else {
                    ids = model.playlistSongs(current.id)
                    loadedId = current.id
                    if (updated != current) onSelect(updated)
                }
            } else { ids = emptyList(); loadedId = null }
        } catch (e: CancellationException) { throw e } catch (e: Exception) { error = e.message ?: "Couldn’t load playlists."; loadedId = null }
        finally { loading = false }
    }
    fun action(block: suspend () -> Unit) {
        if (busy) return
        scope.launch {
            busy = true; error = null
            try { block(); revision++ } catch (e: CancellationException) { throw e } catch (e: Exception) { error = e.message ?: "Playlist update failed." }
            finally { busy = false }
        }
    }
    BackHandler(selected != null && !addSongs && nameDialog == null && !confirmDelete && !showMenu) { onSelect(null); onTracks(emptyList()) }
    val byId = remember(library) { library.associateBy { it.id } }
    val songs = if (loadedId == selected?.id && selected != null && !loading) ids.mapNotNull(byId::get) else emptyList()
    LaunchedEffect(songs, selected?.id, loading) { onTracks(songs) }
    val current = selected
    val listState = key(current?.id) { rememberLazyListState() }
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(top = topSpace + 8.dp, bottom = 24.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(current?.name ?: "Playlists", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (current != null) Text("${current.count} songs" + if (current.readOnly) " · Read only" else "", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
                if (current == null || !current.readOnly) IconButton(modifier = Modifier.semantics { contentDescription = if (current == null) "Create playlist" else "Add songs" }, enabled = !busy, onClick = {
                    if (current == null) { name = ""; managing = null; nameDialog = "Create playlist" }
                    else { search = ""; addSongs = true }
                }) { Text("+", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary) }
            }
        }
        if (loading && if (current == null) playlists.isEmpty() else loadedId != current.id) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        error?.let { message -> item { Row(Modifier.padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) { Text(message, Modifier.weight(1f), color = MaterialTheme.colorScheme.error); TextButton(onClick = { revision++ }) { Text("Retry") } } } }
        if (current == null) {
            if (!loading && playlists.isEmpty()) item { Text("No playlists yet. Tap + to create one.", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            itemsIndexed(playlists, key = { _, item -> item.id }) { _, playlist ->
                Row(Modifier.fillMaxWidth().combinedClickable(onClick = { onTracks(emptyList()); onSelect(playlist) }, onLongClick = if (playlist.readOnly) null else { { managing = playlist; showMenu = true } })
                    .padding(horizontal = 24.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(50.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                        Glyph(BragiIcon.Playlist, null, Modifier.size(25.dp), MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(playlist.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${playlist.count} songs" + if (playlist.readOnly) " · Read only" else "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            if (!loading && ids.isEmpty()) item { Text(if (current.readOnly) "This playlist is empty." else "This playlist is empty. Tap + to add songs.", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (!loading && songs.size < ids.size) item { Text("Some songs are unavailable in your current library.", Modifier.padding(horizontal = 24.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (loadedId == current.id) itemsIndexed(ids, key = { index, id -> "$index:$id" }) { index, id ->
                val track = byId[id]
                val row: @Composable () -> Unit = {
                    if (track != null) TrackRow(track, selected = track.id == currentTrackId, enabled = connected && !loading && !busy) {
                        model.play(songs, ids.take(index).count { it in byId })
                    } else Text("Unavailable song", Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (current.readOnly) row() else {
                    val dismiss = rememberSwipeToDismissBoxState(confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.EndToStart && !busy && !loading) action { model.removePlaylistSong(current.id, index) }
                        false
                    }, positionalThreshold = { it * 0.35f })
                    SwipeToDismissBox(state = dismiss, enableDismissFromStartToEnd = false, enableDismissFromEndToStart = !busy && !loading,
                        backgroundContent = {
                            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = 28.dp),
                                contentAlignment = if (dismiss.dismissDirection == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd) {
                                Glyph(BragiIcon.Delete, "Remove song", Modifier.size(22.dp), MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }, content = { Box(Modifier.background(MaterialTheme.colorScheme.background)) { row() } })
                }
            }
        }
    }
    if (showMenu) AlertDialog(onDismissRequest = { showMenu = false }, title = { Text(managing?.name.orEmpty()) }, text = {
        Column {
            TextButton(onClick = { name = managing?.name.orEmpty(); showMenu = false; nameDialog = "Rename playlist" }) { Text("Rename") }
            TextButton(onClick = { showMenu = false; confirmDelete = true }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        }
    }, confirmButton = { TextButton(onClick = { showMenu = false }) { Text("Cancel") } })
    nameDialog?.let { title ->
        AlertDialog(onDismissRequest = { nameDialog = null }, title = { Text(title) }, text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true) },
            confirmButton = { TextButton(enabled = name.isNotBlank() && !busy, onClick = { val value = name.trim(); val target = managing; nameDialog = null; action { if (target == null) model.createPlaylist(value) else model.renamePlaylist(target.id, value) } }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { nameDialog = null }) { Text("Cancel") } })
    }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("Delete playlist?") }, text = { Text("Delete ${managing?.name}?") },
        confirmButton = { TextButton(onClick = { val target = managing; confirmDelete = false; if (target != null) action { model.deletePlaylist(target.id) } }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } })
    if (addSongs) AlertDialog(onDismissRequest = { addSongs = false }, title = { Text("Add songs") }, text = {
        Column {
            OutlinedTextField(search, { search = it }, label = { Text("Search songs") }, singleLine = true)
            LazyColumn(Modifier.heightIn(max = 400.dp)) {
                itemsIndexed(library.matching(search), key = { _, song -> song.id }) { _, song ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Artwork(song, Modifier.size(42.dp), 8)
                        Column(Modifier.weight(1f).padding(start = 12.dp, top = 8.dp, bottom = 8.dp)) { Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis); Text(song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        TextButton(enabled = !busy, onClick = { current?.let { playlist -> action { model.addPlaylistSong(playlist.id, song.id) } } }) { Text("Add") }
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = { addSongs = false }) { Text("Done") } })
}
