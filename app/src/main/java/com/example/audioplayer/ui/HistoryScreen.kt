package com.example.audioplayer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audioplayer.domain.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * What he played recently and what he plays most, with one way to forget both.
 *
 * The lists come from the play counts the player writes as it starts a track, so nothing here has
 * to be maintained by hand, and clearing the history leaves the tracks and playlists untouched.
 */
@Composable
fun HistoryScreen(viewModel: MainViewModel, onBack: () -> Unit = {}) {
    val recent = remember(viewModel) { viewModel.recentlyPlayed() }
    val most = remember(viewModel) { viewModel.mostPlayed() }
    val recentTracks by recent.collectAsState(initial = emptyList<Track>())
    val mostTracks by most.collectAsState(initial = emptyList<Track>())

    Surface(Modifier.fillMaxSize(), color = ZR7Theme.tokens.page) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("History", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = onBack) { Text("Back") }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 8.dp, end = 8.dp, bottom = 88.dp
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                item { SectionTitle("Recently played") }
                if (recentTracks.isEmpty()) {
                    item { EmptyLine("Nothing played yet.") }
                } else {
                    items(recentTracks, key = { "recent-${it.id}" }) { track ->
                        HistoryRow(track) { viewModel.playTrack(track, recentTracks) }
                    }
                }
                item { SectionTitle("Most played") }
                if (mostTracks.isEmpty()) {
                    item { EmptyLine("Nothing played yet.") }
                } else {
                    items(mostTracks, key = { "most-${it.id}" }) { track ->
                        HistoryRow(track) { viewModel.playTrack(track, mostTracks) }
                    }
                }
                item {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.clearPlayHistory() },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                    ) {
                        Text("Clear history")
                    }
                    Text(
                        "Clearing the history forgets the counts and the last-played times. The " +
                            "tracks stay in your library.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZR7Theme.tokens.textMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = ZR7Theme.tokens.textMuted,
        modifier = Modifier.padding(start = 8.dp, top = 10.dp, bottom = 4.dp)
    )
}

@Composable
private fun EmptyLine(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = ZR7Theme.tokens.textMuted,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
private fun HistoryRow(track: Track, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                style = ZR7Theme.type.rowTitle,
                color = ZR7Theme.tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (track.playCount > 0) {
                    "${track.artist} · played ${track.playCount} times"
                } else {
                    track.artist
                },
                style = ZR7Theme.type.rowSubtitle,
                color = ZR7Theme.tokens.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
