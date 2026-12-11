package com.example.audioplayer.ui

import androidx.compose.foundation.layout.*

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.audioplayer.data.PlaylistEntity
import com.example.audioplayer.domain.Playlist

@Composable
fun PlaylistScreen(viewModel: MainViewModel) {
    var playlistName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        Text(text = "Playlists", style = MaterialTheme.typography.headlineMedium)

        androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))

        TextField(
            value = playlistName,
            onValueChange = { playlistName = it },
            label = { Text(text = "New playlist name") },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { /* create playlist */ },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Create Playlist")
        }

        androidx.compose.foundation.layout.Spacer(Modifier.height(24.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = listOf<Playlist>(
                    Playlist(id = 1, name = "Chill Vibes"),
                    Playlist(id = 2, name = "Workout Mix"),
                    Playlist(id = 3, name = "Focus")
                ),
                key = { it.id.toString() }
            ) { playlist ->
                ListItem(
                    modifier = Modifier.fillMaxWidth().clickable { /* navigate to detail */ },
                    headlineContent = {
                        Text(text = playlist.name, style = MaterialTheme.typography.titleMedium)
                    },
                    supportingContent = {
                        Text(text = "${playlist.trackIds.size} tracks", style = MaterialTheme.typography.bodyMedium)
                    },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Default.PlaylistPlay,
                            contentDescription = "Playlist"
                        )
                    }
                )
            }
        }

        FloatingActionButton(
            onClick = { /* add */ },
            modifier = Modifier.align(Alignment.End).padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add"
            )
        }
    }
}
