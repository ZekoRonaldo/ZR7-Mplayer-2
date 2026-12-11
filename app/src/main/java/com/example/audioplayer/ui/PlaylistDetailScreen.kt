package com.example.audioplayer.ui

import androidx.compose.foundation.layout.*

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.audioplayer.domain.Track

@Composable
fun PlaylistDetailScreen(playlistId: Long, viewModel: MainViewModel) {
    val tracks by viewModel.tracks.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        Text(text = "Playlist #$playlistId", style = MaterialTheme.typography.headlineMedium)

        androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
        ) {
            items(tracks, key = { it.id.toString() }) { track ->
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
        }
    }
}
