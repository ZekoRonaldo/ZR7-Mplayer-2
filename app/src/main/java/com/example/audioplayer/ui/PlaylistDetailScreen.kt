package com.example.audioplayer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PlaylistDetailScreen(playlistId: Long, viewModel: MainViewModel) {
    val tracks by viewModel.playlistTracks.collectAsState()
    val libraryTracks by viewModel.tracks.collectAsState()
    var showLibrary by remember { mutableStateOf(false) }

    LaunchedEffect(playlistId) {
        viewModel.loadPlaylist(playlistId)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        Text(text = "Playlist #$playlistId", style = MaterialTheme.typography.headlineMedium)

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
                ListItem(
                    modifier = Modifier.fillMaxWidth().clickable { viewModel.playTrack(track) },
                    headlineContent = {
                        Text(text = track.title, style = MaterialTheme.typography.titleMedium)
                    },
                    supportingContent = {
                        Text(text = track.artist, style = MaterialTheme.typography.bodyMedium)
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
