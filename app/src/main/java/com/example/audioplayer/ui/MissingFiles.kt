package com.example.audioplayer.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audioplayer.domain.Track
import com.example.audioplayer.domain.UnavailableTracks

/**
 * What a row says and offers when its file is not where the library last saw it.
 *
 * The row stays in the list, in the playlist and in the folder it was in: a file that is not on the
 * device is no reason to lose the place he put the track. Looking for the file again is the row's
 * own action; removing rows happens in one place only, the library's clean-up, so nothing is
 * deleted from a menu he did not open on purpose.
 */
@Composable
internal fun MissingFileMark() {
    Text(
        UnavailableTracks.NOT_FOUND,
        style = MaterialTheme.typography.labelSmall,
        color = ZR7Theme.tokens.accent,
        modifier = Modifier.padding(top = 2.dp)
    )
}

/** The one entry a missing row carries: look for the file again. */
@Composable
internal fun MissingFileLocateItem(onLocate: () -> Unit) {
    DropdownMenuItem(text = { Text("Locate file") }, onClick = onLocate)
}

/**
 * The clean-up: what is missing, what removing it costs, and the question before it happens.
 *
 * The wording is the point. A missing row is invisible in a folder he no longer opens, so this is
 * the one place he is told the count, shown the titles, and told that the playlist entries go with
 * them and that his files are untouched because there are none.
 */
@Composable
internal fun MissingTracksDialog(
    tracks: List<Track>,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (tracks.size == 1) "1 file not found" else tracks.size.toString() + " files not found")
        },
        text = {
            Column {
                Text(
                    "Removing them takes their playlist entries with them. Your files are not " +
                        "touched: they are not on the device."
                )
                Spacer(Modifier.height(10.dp))
                tracks.take(20).forEach { track ->
                    Text(
                        track.title + " · " + track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZR7Theme.tokens.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (tracks.size > 20) {
                    Text(
                        "and " + (tracks.size - 20) + " more",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZR7Theme.tokens.textMuted
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onRemove) {
                Text(if (tracks.size == 1) "Remove it" else "Remove all " + tracks.size)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Keep them") } }
    )
}
