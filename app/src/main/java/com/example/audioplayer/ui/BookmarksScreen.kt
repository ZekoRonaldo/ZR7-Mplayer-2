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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * The places he kept, in one list.
 *
 * A bookmark is a place in a file: the file by path, the position in milliseconds, and a name he
 * gave it or the time it sits at. Keeping one never changes the file, and going back to one never
 * deletes anything.
 */
@Composable
fun BookmarksScreen(viewModel: MainViewModel, onBack: () -> Unit = {}) {
    val bookmarks by viewModel.bookmarks.collectAsState()
    val tracks by viewModel.tracks.collectAsState()
    val message by viewModel.extraMessage.collectAsState()
    var label by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.loadBookmarks() }

    Surface(Modifier.fillMaxSize(), color = ZR7Theme.tokens.page) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Bookmarks",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onBack) { Text("Back") }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(
                    if (bookmarks.isEmpty()) {
                        "No places kept yet. Play something long and keep the place you want to come back to."
                    } else {
                        bookmarks.size.toString() + " places kept. They belong to the file, so a rescan " +
                            "does not lose them."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Name this place, or leave it empty") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        viewModel.addBookmarkAtCurrentPosition(label)
                        label = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Keep this place")
                }
                if (message != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            message ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZR7Theme.tokens.textMuted,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.dismissExtraMessage() }) { Text("Dismiss") }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp, end = 16.dp, bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(bookmarks, key = { it.id }) { bookmark ->
                    val track = tracks.firstOrNull { it.filePath == bookmark.trackPath }
                    Surface(
                        Modifier.fillMaxWidth(),
                        color = ZR7Theme.tokens.page,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ZR7Theme.tokens.border)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    bookmark.displayLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (track == null) {
                                        "This file is not in the library right now, so the place waits for it."
                                    } else {
                                        track.title + " · " + bookmark.positionLabel
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZR7Theme.tokens.textMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(onClick = { viewModel.jumpToBookmark(bookmark) }) { Text("Go") }
                            TextButton(onClick = { viewModel.removeBookmark(bookmark.id) }) { Text("Remove") }
                        }
                    }
                }
            }
        }
    }
}
