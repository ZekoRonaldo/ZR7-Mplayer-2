package com.example.audioplayer.ui


import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp


@Composable
fun PlaylistDetailScreen(playlistId: Long, viewModel: MainViewModel) {
    val tracks by viewModel.playlistTracks.collectAsState()
    val libraryTracks by viewModel.tracks.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    var showLibrary by remember { mutableStateOf(false) }
    var nameDraft by remember { mutableStateOf("") }
    var nameLoaded by remember { mutableStateOf(false) }

    val playlistName = playlists.firstOrNull { it.id == playlistId }?.name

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
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        Text(
            text = playlistName ?: "Playlist #$playlistId",
            style = MaterialTheme.typography.headlineMedium
        )

        androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))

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
                label = { Text("Playlist name") }
            )
            Button(
                onClick = { viewModel.renamePlaylist(playlistId, nameDraft) },
                enabled = nameDraft.isNotBlank() && nameDraft.trim() != playlistName
            ) {
                Text("Rename")
            }
        }

        androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))

        Button(onClick = { showLibrary = !showLibrary }, modifier = Modifier.fillMaxWidth()) {
            Text(if (showLibrary) "Hide library" else "Add tracks from library")
        }

        androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))

        if (tracks.isEmpty() && !showLibrary) {
            Text(
                text = "This playlist is empty. Add tracks from your library.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tracks, key = { "playlist-${it.id}" }) { track ->
                val position = tracks.indexOf(track)
                ListItem(
                    modifier = Modifier.fillMaxWidth().clickable { viewModel.playTrack(track, tracks) },
                    headlineContent = {
                        Text(text = track.title, style = MaterialTheme.typography.titleMedium)
                    },
                    supportingContent = {
                        Text(text = track.artist, style = MaterialTheme.typography.bodyMedium)
                    },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.moveTrackInPlaylist(playlistId, track, -1) },
                                enabled = position > 0
                            ) {
                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move up")
                            }
                            IconButton(
                                onClick = { viewModel.moveTrackInPlaylist(playlistId, track, 1) },
                                enabled = position in 0 until tracks.lastIndex
                            ) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move down")
                            }
                            IconButton(onClick = { viewModel.removeTrackFromPlaylist(playlistId, track) }) {
                                Icon(Icons.Default.Close, contentDescription = "Remove from playlist")
                            }
                        }
                    }
                )
            }
            if (showLibrary) {
                items(libraryTracks, key = { "library-${it.id}" }) { track ->
                    ListItem(
                        modifier = Modifier.fillMaxWidth().clickable {
                            viewModel.addTrackToPlaylist(playlistId, track)
                        },
                        headlineContent = {
                            Text(text = track.title, style = MaterialTheme.typography.bodyMedium)
                        },
                        supportingContent = {
                            Text(text = "Add to playlist", style = MaterialTheme.typography.labelSmall)
                        }
                    )
                }
            }
        }
    }
}
