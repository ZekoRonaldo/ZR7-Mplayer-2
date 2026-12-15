package com.example.audioplayer.ui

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import com.example.audioplayer.domain.Bookmarks
import com.example.audioplayer.domain.Duplicates
import com.example.audioplayer.domain.Track

/**
 * The same recording stored twice, in groups.
 *
 * Nothing here deletes a file. The only action is taking one copy out of the library, which leaves
 * the file on the phone exactly where it is, and it only happens after he says yes to that copy.
 */
@Composable
fun DuplicateScreen(viewModel: MainViewModel, onBack: () -> Unit = {}) {
    val groups by viewModel.duplicateGroups.collectAsState()
    val message by viewModel.duplicateMessage.collectAsState()
    var pendingRemoval by remember { mutableStateOf<Track?>(null) }

    LaunchedEffect(Unit) { viewModel.loadDuplicates() }

    Surface(Modifier.fillMaxSize(), color = ZR7Theme.tokens.page) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Duplicates",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onBack) { Text("Back") }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(Duplicates.summary(groups), style = MaterialTheme.typography.bodyMedium)
                message?.let { shown ->
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            shown,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZR7Theme.tokens.textMuted,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.dismissDuplicateMessage() }) { Text("Close") }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(groups, key = { it.title + "|" + it.artist }) { group ->
                    val keeper = Duplicates.keeper(group)
                    Surface(
                        Modifier.fillMaxWidth(),
                        color = ZR7Theme.tokens.page,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ZR7Theme.tokens.border)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(
                                group.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                group.artist + " · " + group.size + " copies",
                                style = MaterialTheme.typography.bodySmall,
                                color = ZR7Theme.tokens.textMuted
                            )
                            Spacer(Modifier.height(6.dp))
                            group.copies.forEach { copy ->
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            copy.filePath.substringAfterLast('/'),
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            Bookmarks.timeLabel(copy.durationMs) +
                                                " · played " + copy.playCount + " times" +
                                                if (copy.id == keeper.id) " · suggested to keep" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ZR7Theme.tokens.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    TextButton(onClick = { pendingRemoval = copy }) { Text("Remove") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val removing = pendingRemoval
    if (removing != null) {
        AlertDialog(
            onDismissRequest = { pendingRemoval = null },
            title = { Text("Take this copy out of the library?") },
            text = {
                Text(
                    removing.filePath.substringAfterLast('/') +
                        " will be removed from the library and from any playlist it is in. " +
                        "The file on your phone is not deleted or changed, and a rescan will find " +
                        "it again."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.removeDuplicateFromLibrary(removing)
                    pendingRemoval = null
                }) { Text("Remove from library") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoval = null }) { Text("Keep it") }
            }
        )
    }
}
