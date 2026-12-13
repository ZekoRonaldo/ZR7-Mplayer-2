package com.example.audioplayer.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.audioplayer.domain.Track
import com.example.audioplayer.domain.UnavailableTracks

/**
 * What a row says and offers when its file is not where the library last saw it.
 *
 * The row stays in the list, in the playlist and in the folder it was in: a file that is not on the
 * device is no reason to lose the place he put the track. Every action here is his own tap, and the
 * words say what will actually happen rather than hiding it behind "remove".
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

/** The two entries a missing row carries, wherever the row is shown. */
@Composable
internal fun MissingFileMenuItems(
    onLocate: () -> Unit,
    onDrop: () -> Unit,
    dropLabel: String = "Remove from library"
) {
    DropdownMenuItem(text = { Text("Locate file") }, onClick = onLocate)
    DropdownMenuItem(text = { Text(dropLabel) }, onClick = onDrop)
}

/** The question asked before an entry is forgotten, saying what goes with it. */
@Composable
internal fun MissingFileDropDialog(
    track: Track,
    consequence: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Remove " + track.title + "?") },
        text = { Text(consequence) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Remove") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Keep it") } }
    )
}
