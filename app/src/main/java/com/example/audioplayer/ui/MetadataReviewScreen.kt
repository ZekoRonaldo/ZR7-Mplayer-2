package com.example.audioplayer.ui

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audioplayer.data.TrackOverrideEntity
import com.example.audioplayer.domain.Track

/**
 * The names the app worked out for itself, in one place, so they can be kept or corrected.
 *
 * Every one of these came from a file name or a folder rather than from a tag. Keeping them turns a
 * guess into his own choice, and correcting one album names every track in it at once, because that
 * is the unit he thinks in.
 */
@Composable
fun MetadataReviewScreen(viewModel: MainViewModel, onBack: () -> Unit = {}) {
    val tracks by viewModel.tracks.collectAsState()
    val message by viewModel.nameMessage.collectAsState()
    var editing by remember { mutableStateOf<GuessedGroup?>(null) }

    val guessed = tracks.filter {
        it.artistSource == TrackOverrideEntity.SOURCE_INFERRED ||
            it.albumSource == TrackOverrideEntity.SOURCE_INFERRED
    }
    val groups = guessed
        .groupBy { it.album + "|" + it.artist }
        .map { (key, groupTracks) ->
            GuessedGroup(
                key = key,
                album = groupTracks.first().album,
                artist = groupTracks.first().artist,
                tracks = groupTracks,
                artistGuessed = groupTracks.first().artistSource == TrackOverrideEntity.SOURCE_INFERRED,
                albumGuessed = groupTracks.first().albumSource == TrackOverrideEntity.SOURCE_INFERRED
            )
        }
        .sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER) { group: GuessedGroup -> group.artist }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { group: GuessedGroup -> group.album }
        )

    Surface(Modifier.fillMaxSize(), color = ZR7Theme.tokens.page) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Guessed names",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onBack) { Text("Back") }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(
                    if (guessed.isEmpty()) {
                        "Every name in your library came from the file itself."
                    } else {
                        guessed.size.toString() + " tracks carry a name the app worked out from a file " +
                            "name or a folder, not from a tag."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Keeping a name makes it yours, and it stays through every scan. Nothing here is " +
                        "written into your audio files.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZR7Theme.tokens.textMuted
                )
                message?.let { line ->
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            line,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZR7Theme.tokens.accent,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.dismissNameMessage() }) {
                            Text("Close", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (guessed.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.keepGuessedNames(guessed) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Keep all " + guessed.size + " as they are")
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 8.dp,
                    end = 8.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(groups, key = { it.key }) { group ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                group.album,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                group.artist + "  ·  " + group.tracks.size + " tracks" +
                                    if (group.albumGuessed || group.artistGuessed) "  ·  guessed" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZR7Theme.tokens.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = { editing = group }) { Text("Change") }
                    }
                }
            }
        }
    }

    val target = editing
    if (target != null) {
        var artist by remember(target.key) { mutableStateOf(target.artist) }
        var album by remember(target.key) { mutableStateOf(target.album) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Name this album") },
            text = {
                Column {
                    Text(
                        "This names all " + target.tracks.size + " tracks in it at once.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZR7Theme.tokens.textMuted
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = artist,
                        onValueChange = { artist = it },
                        label = { Text("Artist") },
                        singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = album,
                        onValueChange = { album = it },
                        label = { Text("Album") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.correctGroup(target.tracks, artist, album)
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editing = null }) { Text("Cancel") }
            }
        )
    }
}

/** One album's worth of guessed names, which is the unit he corrects. */
private data class GuessedGroup(
    val key: String,
    val album: String,
    val artist: String,
    val tracks: List<Track>,
    val artistGuessed: Boolean,
    val albumGuessed: Boolean
)
