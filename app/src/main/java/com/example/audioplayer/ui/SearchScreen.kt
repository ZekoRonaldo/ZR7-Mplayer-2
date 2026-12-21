package com.example.audioplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.example.audioplayer.domain.PlaybackState

/**
 * Search across the library: one field, the tracks that match as you type.
 *
 * The field is the same glass as every other surface, so the ink is the app's ink rather than a
 * Material default. Results are the component set's track rows; tapping one starts it playing and
 * opens Now Playing, the same as tapping a row on Home.
 */
@Composable
fun SearchScreen(
    viewModel: MainViewModel,
    onOpenNowPlaying: () -> Unit = {}
) {
    val query by viewModel.searchQuery.collectAsState()
    val results by viewModel.visibleTracks.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    // The row of the track the player has loaded, so a result shows it is the one playing.
    val playingTrackId = when (val state = playbackState) {
        is PlaybackState.Playing -> state.track.id
        is PlaybackState.Paused -> state.track.id
        is PlaybackState.Buffering -> state.track.id
        else -> null
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Text(
            panelHeading("Search"),
            style = ZR7Theme.type.headline,
            color = ZR7Theme.tokens.textPrimary
        )
        Spacer(Modifier.height(12.dp))

        val fieldShape = RoundedCornerShape(AuroraRadius.chip)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(fieldShape)
                .background(Color(0x8CF6F2FF))
                .border(1.dp, Color(0xCCFFFFFF), fieldShape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Zr7Icon(
                Zr7Icons.Search,
                contentDescription = null,
                tint = ZR7Theme.tokens.textMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = query,
                onValueChange = viewModel::setSearchQuery,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = ZR7Theme.tokens.textPrimary
                ),
                cursorBrush = SolidColor(ZR7Theme.tokens.accent),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            "Search title, artist or album",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZR7Theme.tokens.textMuted
                        )
                    }
                    inner()
                }
            )
            if (query.isNotEmpty()) {
                Zr7Icon(
                    Zr7Icons.Close,
                    contentDescription = "Clear search",
                    tint = ZR7Theme.tokens.textMuted,
                    modifier = Modifier.size(18.dp).clickable { viewModel.setSearchQuery("") }
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        when {
            query.isBlank() -> Text(
                "Type to search the library. Every track the app can see is included.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            results.isEmpty() -> Text(
                "Nothing matches \"$query\".",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            else -> {
                Text(
                    "${results.size} ${if (results.size == 1) "track" else "tracks"}",
                    style = ZR7Theme.type.sectionLabel,
                    color = ZR7Theme.tokens.textMuted
                )
                Spacer(Modifier.height(4.dp))
                LazyColumn(Modifier.fillMaxWidth()) {
                    items(results, key = { it.id.toString() }) { track ->
                        AuroraTrackItem(
                            title = track.title,
                            artist = track.artist,
                            durationMs = track.durationMs,
                            model = track.albumArtUri,
                            isPlaying = track.id == playingTrackId,
                            seed = track.title + track.artist,
                            onClick = {
                                viewModel.playTrack(track)
                                onOpenNowPlaying()
                            }
                        )
                    }
                }
            }
        }
    }
}
