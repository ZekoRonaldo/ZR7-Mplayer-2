package com.example.audioplayer.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import coil.compose.rememberAsyncImagePainter
import com.example.audioplayer.domain.Track

@Composable
fun LibraryScreen(viewModel: MainViewModel) {
    val tracks by viewModel.tracks.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            when {
                isLoading -> CenteredLoading()
                tracks.isEmpty() -> EmptyState()
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(tracks, key = { it.id.toString() }) { track ->
                        TrackRow(track = track, onClick = { viewModel.playTrack(track) })
                    }
                }
            }
            FloatingActionButton(
                onClick = { /* MediaStore scanning is the next library implementation task. */ },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            ) { androidx.compose.material3.Icon(Icons.Default.Add, contentDescription = "Scan music") }
        }
    }
}

@Composable
private fun TrackRow(track: Track, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        headlineContent = { Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1) },
        supportingContent = { Text("${track.artist} · ${track.album}", style = MaterialTheme.typography.bodyMedium, maxLines = 1) },
        leadingContent = {
            if (track.albumArtUri != null) {
                Image(rememberAsyncImagePainter(track.albumArtUri), contentDescription = "Album artwork", modifier = Modifier.size(52.dp), contentScale = ContentScale.Crop)
            } else {
                androidx.compose.material3.Icon(Icons.Default.Album, contentDescription = "Album artwork", modifier = Modifier.size(52.dp))
            }
        }
    )
}

@Composable
private fun CenteredLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        androidx.compose.material3.CircularProgressIndicator()
    }
}

@Composable
private fun EmptyState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("No tracks found. Grant audio access and scan your library.", style = MaterialTheme.typography.bodyLarge)
    }
}
