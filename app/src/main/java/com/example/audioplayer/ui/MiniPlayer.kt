package com.example.audioplayer.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.audioplayer.domain.PlaybackState

@Composable
fun MiniPlayer(viewModel: MainViewModel, onOpenNowPlaying: () -> Unit = {}) {
    val playbackState by viewModel.playbackState.collectAsState()
    val track = when (val state = playbackState) {
        is PlaybackState.Playing -> state.track
        is PlaybackState.Paused -> state.track
        is PlaybackState.Buffering -> state.track
        else -> null
    } ?: return

    Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface) {
        Card(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).clickable(onClick = onOpenNowPlaying),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (track.albumArtUri != null) {
                    Image(rememberAsyncImagePainter(track.albumArtUri), contentDescription = "Album artwork", modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                } else {
                    Icon(Icons.Default.Album, contentDescription = "Album artwork", modifier = Modifier.size(48.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                    Text(track.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
                IconButton(onClick = viewModel::togglePlayback) {
                    Icon(if (playbackState is PlaybackState.Playing) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play or pause")
                }
            }
        }
    }
}

