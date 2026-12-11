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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PlaylistScreen(viewModel: MainViewModel, onOpenPlaylist: (Long) -> Unit = {}) {
    var playlistName by remember { mutableStateOf("") }
    val playlists by viewModel.playlists.collectAsState()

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
            onClick = {
                viewModel.createPlaylist(playlistName)
                playlistName = ""
            },
            enabled = playlistName.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Create Playlist")
        }

        androidx.compose.foundation.layout.Spacer(Modifier.height(24.dp))

        if (playlists.isEmpty()) {
            Text(
                text = "No playlists yet. Name one above and create it.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(playlists, key = { it.id.toString() }) { playlist ->
                    ListItem(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenPlaylist(playlist.id) },
                        headlineContent = {
                            Text(text = playlist.name, style = MaterialTheme.typography.titleMedium)
                        },
                        supportingContent = {
                            Text(
                                text = "Created ${android.text.format.DateFormat.format("d MMM yyyy", playlist.createdAt)}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Default.PlaylistPlay,
                                contentDescription = "Playlist"
                            )
                        },
                        trailingContent = {
                            IconButton(onClick = { viewModel.deletePlaylist(playlist.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete playlist")
                            }
                        }
                    )
                }
            }
        }
    }
}
