package com.example.audioplayer.ui


import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.audioplayer.domain.LibrarySearch
import com.example.audioplayer.domain.Track


/**
 * One playlist: its name, the rename field, the tracks in order and the library to add from.
 *
 * Every control is the one that was here before - the rename field and its button, the add and hide
 * button, the up, down and remove buttons on each track, and the empty state - restyled into the
 * same rows and cards the rest of the app now uses.
 */
@Composable
fun PlaylistDetailScreen(playlistId: Long, viewModel: MainViewModel) {
    val tracks by viewModel.playlistTracks.collectAsState()
    val unavailableIds by viewModel.unavailableIds.collectAsState()
    val fileMessage by viewModel.fileMessage.collectAsState()
    val libraryTracks by viewModel.tracks.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    var showLibrary by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("") }
    var nameDraft by remember { mutableStateOf("") }
    var nameLoaded by remember { mutableStateOf(false) }

    val playlistName = playlists.firstOrNull { it.id == playlistId }?.name
    val playlistCover = playlists.firstOrNull { it.id == playlistId }?.coverArtUri
    // The picker hands back a one-moment permission, so the app copies the picture into its own
    // files rather than keeping a reference that would stop working.
    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { picked -> if (picked != null) viewModel.setPlaylistCover(playlistId, picked) }
    // The save dialog is his: the app writes the playlist file where he points, never into a music
    // folder of its own choosing.
    val playlistExport = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { destination -> if (destination != null) viewModel.exportPlaylist(playlistId, destination) }

    LaunchedEffect(playlistId) {
        viewModel.loadPlaylist(playlistId)
    }

    // Fill the rename field once the playlist itself has arrived.
    LaunchedEffect(playlistName) {
        if (!nameLoaded && playlistName != null) {
            nameDraft = playlistName
            nameLoaded = true
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 16.dp)
    ) {
        Text(
            text = panelHeading(playlistName ?: "Playlist #$playlistId"),
            style = ZR7Theme.type.headline,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp)
        )
        Text(
            if (tracks.isEmpty()) "No tracks yet" else "${tracks.size} tracks",
            style = MaterialTheme.typography.bodyMedium,
            color = ZR7Theme.tokens.textMuted,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
        )
        fileMessage?.let { message ->
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )
        }

        Spacer(Modifier.height(14.dp))
        DesignGroup(Modifier.fillMaxWidth(), containerColor = ZR7Theme.tokens.card) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(editorialRadius(16.dp)),
                    label = { Text("Playlist name") }
                )
                Button(
                    onClick = { viewModel.renamePlaylist(playlistId, nameDraft) },
                    enabled = nameDraft.isNotBlank() && nameDraft.trim() != playlistName
                ) {
                    Text("Rename")
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(onClick = { showLibrary = !showLibrary }, modifier = Modifier.fillMaxWidth()) {
                Text(if (showLibrary) "Hide library" else "Add tracks from library")
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { coverPicker.launch("image/*") },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (playlistCover == null) "Choose cover" else "Change cover")
                }
                if (playlistCover != null) {
                    TextButton(onClick = { viewModel.clearPlaylistCover(playlistId) }) {
                        Text("Remove cover")
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            TextButton(
                onClick = { playlistExport.launch((playlistName ?: "playlist") + ".m3u") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save as .m3u")
            }
        }

        Spacer(Modifier.height(16.dp))
        SectionLabel(if (tracks.isEmpty()) "TRACKS" else "TRACKS · ${tracks.size}")

        // A playlist can be long enough that finding one track in it is a scroll. This narrows the
        // list he is looking at, in the same order, and it never changes the playlist itself.
        if (tracks.isNotEmpty()) {
            OutlinedTextField(
                value = filter,
                onValueChange = { filter = it },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                singleLine = true,
                shape = RoundedCornerShape(editorialRadius(16.dp)),
                label = { Text("Search this playlist") },
                trailingIcon = {
                    if (filter.isNotEmpty()) {
                        IconButton(onClick = { filter = "" }) {
                            Text("Clear", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            )
        }

        if (tracks.isEmpty() && !showLibrary) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "This playlist is empty. Add tracks from your library.",
                style = MaterialTheme.typography.bodyMedium,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        }

        val shownTracks = LibrarySearch.narrow(tracks, filter)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (shownTracks.isEmpty() && filter.isNotBlank()) {
                item {
                    Text(
                        "Nothing in this playlist matches.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZR7Theme.tokens.textMuted,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                    )
                }
            }
            items(shownTracks, key = { "playlist-${it.id}" }) { track ->
                val position = tracks.indexOf(track)
                PlaylistTrackRow(
                    track = track,
                    canMoveUp = position > 0,
                    canMoveDown = position in 0 until tracks.lastIndex,
                    unavailable = track.id in unavailableIds,
                    onClick = {
                        if (track.id in unavailableIds) {
                            viewModel.locateTrack(track)
                        } else {
                            viewModel.playTrack(track, tracks)
                        }
                    },
                    onLocate = { viewModel.locateTrack(track) },
                    onMoveUp = { viewModel.moveTrackInPlaylist(playlistId, track, -1) },
                    onMoveDown = { viewModel.moveTrackInPlaylist(playlistId, track, 1) },
                    onRemove = { viewModel.removeTrackFromPlaylist(playlistId, track) }
                )
            }
            if (showLibrary) {
                item { SectionLabel("FROM YOUR LIBRARY") }
                items(libraryTracks, key = { "library-${it.id}" }) { track ->
                    LibraryTrackRow(track = track, onAdd = {
                        viewModel.addTrackToPlaylist(playlistId, track)
                    })
                }
            }
        }
    }
}

/** A track inside the playlist: artwork, title over artist, and the three controls it always had. */
@Composable
private fun PlaylistTrackRow(
    track: Track,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    unavailable: Boolean,
    onClick: () -> Unit,
    onLocate: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth()
            .editorialRule()
            .clip(RoundedCornerShape(editorialRadius(16.dp)))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkThumb(track)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                style = ZR7Theme.type.rowTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                track.artist,
                style = ZR7Theme.type.rowSubtitle,
                color = ZR7Theme.tokens.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (unavailable) MissingFileMark()
        }
        if (unavailable) {
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More actions")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    MissingFileLocateItem {
                        menuOpen = false
                        onLocate()
                    }
                    DropdownMenuItem(
                        text = { Text("Remove from playlist") },
                        onClick = {
                            menuOpen = false
                            onRemove()
                        }
                    )
                }
            }
        }
        IconButton(onClick = onMoveUp, enabled = canMoveUp) {
            Icon(
                Icons.Default.KeyboardArrowUp,
                contentDescription = "Move up",
                tint = ZR7Theme.tokens.textMuted
            )
        }
        IconButton(onClick = onMoveDown, enabled = canMoveDown) {
            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = "Move down",
                tint = ZR7Theme.tokens.textMuted
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Remove from playlist",
                tint = ZR7Theme.tokens.textMuted
            )
        }
    }
}

/** A library track offered for adding: the same thumb and title, with one add action. */
@Composable
private fun LibraryTrackRow(track: Track, onAdd: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .editorialRule()
            .clip(RoundedCornerShape(editorialRadius(16.dp)))
            .clickable(onClick = onAdd)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkThumb(track)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "Add to playlist",
                style = MaterialTheme.typography.labelSmall,
                color = ZR7Theme.tokens.textMuted
            )
        }
        Icon(
            Icons.Default.Add,
            contentDescription = "Add to playlist",
            tint = controlTint()
        )
    }
}

/** The 56dp rounded artwork both rows use, with the themed placeholder when a track has none. */
@Composable
private fun ArtworkThumb(track: Track) {
    // The same cover fade as the library rows: a cover arriving changes over rather than snapping.
    val artworkMs = Motion.durationMs(Motion.ARTWORK_MS, rememberMotionEnabled())
    Crossfade(
        targetState = track.albumArtUri,
        animationSpec = tween(artworkMs),
        label = "playlist-artwork",
        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(editorialRadius(12.dp, artwork = true)))
    ) { cover ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (cover != null) {
                Image(
                    painter = rememberAsyncImagePainter(cover),
                    contentDescription = "Album artwork",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                ArtworkPlaceholder(
                    track.filePath.ifEmpty { track.title + track.artist },
                    Modifier.fillMaxSize()
                ) {
                    Icon(
                        Icons.Default.Album,
                        contentDescription = "Album artwork",
                        tint = ZR7Theme.tokens.textMuted
                    )
                }
            }
        }
    }
}


