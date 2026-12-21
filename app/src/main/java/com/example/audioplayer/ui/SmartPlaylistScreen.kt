package com.example.audioplayer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audioplayer.domain.LibraryBrowse
import com.example.audioplayer.domain.SmartPlaylists

/**
 * One of the lists that build themselves, and nothing to edit.
 *
 * The list is worked out from the library every time it is opened, so it is never out of date and
 * there is nothing to keep in step with a scan.
 */
@Composable
fun SmartPlaylistScreen(
    kindId: String?,
    viewModel: MainViewModel,
    onBack: () -> Unit = {},
    onOpenArtist: (String) -> Unit = {}
) {
    val kind = SmartPlaylists.Kind.of(kindId)
    val tracks by viewModel.tracks.collectAsState()

    Surface(Modifier.fillMaxSize(), color = Color.Transparent) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    panelHeading(kind?.label ?: "Smart list"),
                    style = ZR7Theme.type.headline,
                    color = ZR7Theme.tokens.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onBack) { Text("Back") }
            }
            if (kind == null) {
                Text(
                    "That list does not exist.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else {
                // Nothing here returns early. A composable that returns from inside its own
                // lambda skips the end of the group Compose opened for it, and the frame dies
                // later with an IndexOutOfBoundsException at the end of the root group. That was
                // the crash on every preset list; every branch below is an if/else instead.
                Text(
                    kind.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZR7Theme.tokens.textMuted,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(10.dp))

                if (kind == SmartPlaylists.Kind.BY_ARTIST) {
                    val artists = LibraryBrowse.artists(tracks)
                    val empty = SmartPlaylists.emptyMessage(kind, tracks.size, artists.size)
                    if (empty != null) {
                        Text(
                            empty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZR7Theme.tokens.textMuted,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(artists, key = { it.artist }) { group ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenArtist(group.artist) }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            group.artist,
                                            style = MaterialTheme.typography.bodyLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            group.trackCount.toString() + " tracks  ·  " +
                                                group.albums.size + " albums" +
                                                if (group.fromFolder) "  ·  named from the folder" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ZR7Theme.tokens.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val list = SmartPlaylists.tracks(kind, tracks)
                    val empty = SmartPlaylists.emptyMessage(kind, tracks.size, list.size)
                    if (empty != null) {
                        Text(
                            empty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZR7Theme.tokens.textMuted,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    } else {
                        if (list.size >= SmartPlaylists.LIMIT) {
                            Text(
                                "The first " + SmartPlaylists.LIMIT + " of them.",
                                style = MaterialTheme.typography.labelSmall,
                                color = ZR7Theme.tokens.textMuted,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                            )
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(list, key = { it.id }) { track ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.playTrack(track, list) }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            track.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            track.artist + "  ·  " + track.album,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ZR7Theme.tokens.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (track.playCount > 0) {
                                        Text(
                                            track.playCount.toString() + " plays",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ZR7Theme.tokens.textMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
