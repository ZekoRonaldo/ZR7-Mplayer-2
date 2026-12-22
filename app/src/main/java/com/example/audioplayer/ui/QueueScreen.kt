package com.example.audioplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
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
import coil.compose.rememberAsyncImagePainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audioplayer.domain.LibrarySearch

/**
 * What is queued, in order, and the three things he can do to it: move it up, move it down, drop it.
 *
 * The list comes from the player, not from a copy, so a track that ends on its own moves the
 * highlight with it, and an edit here is the same queue the app restores on the next launch.
 */
@Composable
fun QueueScreen(viewModel: MainViewModel, onBack: () -> Unit = {}) {
    val queue by viewModel.queue.collectAsState()
    val queueIndex by viewModel.queueIndex.collectAsState()
    val showAlbumArt by viewModel.showAlbumArt.collectAsState()
    var filter by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var showSave by remember { mutableStateOf(false) }
    var saveName by remember { mutableStateOf("") }

    Surface(Modifier.fillMaxSize(), color = Color.Transparent) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AuroraIconButton(
                    icon = Zr7Icons.KeyboardArrowLeft,
                    contentDescription = "Back",
                    onClick = onBack,
                    size = 40.dp,
                    fill = Color.Transparent
                )
                Text(
                    if (queue.isEmpty()) "Queue" else "Queue (${queue.size})",
                    style = ZR7Theme.type.headline,
                    color = ZR7Theme.tokens.textPrimary,
                    modifier = Modifier.weight(1f).padding(start = 4.dp)
                )
                // His top bar carries a three-dot; the queue's search lives in it, so the page
                // opens on his two buttons and the list.
                Box {
                    AuroraIconButton(
                        icon = Zr7Icons.MoreVert,
                        contentDescription = "Queue actions",
                        onClick = { menuOpen = true },
                        size = 40.dp,
                        fill = Color.Transparent
                    )
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(if (searchOpen) "Hide the search" else "Search the queue") },
                            onClick = { menuOpen = false; searchOpen = !searchOpen }
                        )
                    }
                }
            }
            if (queue.isNotEmpty()) {
                // His two pills: Clear, and Save, which writes the queue out as a playlist.
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QueuePill("Clear", Zr7Icons.Delete) { confirmClear = true }
                    QueuePill("Save", Zr7Icons.PlaylistPlay) { showSave = true }
                }
            }
            if (queue.isEmpty()) {
                Text(
                    "Nothing is queued yet. Play something and it appears here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZR7Theme.tokens.textMuted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            } else {
                // The queue is the order he built, so a search here only narrows what is shown:
                // moving a row still moves it in the real queue, at its real position.
                // The same glass field as Search and Playlists, behind the three-dot until asked.
                if (searchOpen) {
                    val fieldShape = RoundedCornerShape(AuroraRadius.chip)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(fieldShape)
                            .background(Color(0x66FFFFFF))
                            .border(1.dp, Color(0xCCFFFFFF), fieldShape)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Zr7Icon(
                            Zr7Icons.Search,
                            contentDescription = null,
                            tint = ZR7Theme.tokens.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        BasicTextField(
                            value = filter,
                            onValueChange = { filter = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = ZR7Theme.tokens.textPrimary
                            ),
                            cursorBrush = SolidColor(ZR7Theme.tokens.accent),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (filter.isEmpty()) {
                                    Text(
                                        "Search the queue",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ZR7Theme.tokens.textMuted
                                    )
                                }
                                inner()
                            }
                        )
                    }
                }
                val shown = queue.withIndex().filter { LibrarySearch.matches(it.value, filter) }
                if (shown.isEmpty()) {
                    Text(
                        "Nothing in the queue matches.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZR7Theme.tokens.textMuted,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(shown, key = { "queue-${it.index}-${it.value.id}" }) { entry ->
                        val index = entry.index
                        val track = entry.value
                        Row(
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(AuroraRadius.card))
                                .background(
                                    if (index == queueIndex) Color(0x33FFFFFF) else Color(0x1AFFFFFF)
                                )
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // His board numbers the queue, so the position he is moving a track to
                            // is readable without counting rows.
                            Text(
                                "${entry.index + 1}",
                                style = ZR7Theme.type.rowSubtitle,
                                color = ZR7Theme.tokens.textMuted,
                                modifier = Modifier.width(20.dp)
                            )
                            if (showAlbumArt) {
                                // The seeded tile is the base, and the cover draws over it. That
                                // is the fix for the blank 44dp row: the row used to pick the
                                // cover branch whenever albumArtUri was set, so when the painter
                                // could not load (no file, no loader) it drew nothing at all and
                                // the tile underneath was never there to show.
                                Box(
                                    Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(AuroraRadius.tile))
                                ) {
                                    ArtworkPlaceholder(
                                        track.filePath.ifEmpty { track.title },
                                        Modifier.fillMaxSize()
                                    ) {
                                        Zr7Icon(
                                            Zr7Icons.Album,
                                            contentDescription = null,
                                            tint = ZR7Theme.tokens.textMuted,
                                            modifier = Modifier.fillMaxSize(0.42f)
                                        )
                                    }
                                    val cover = track.albumArtUri
                                    if (cover != null) {
                                        Image(
                                            painter = rememberAsyncImagePainter(cover),
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    track.title,
                                    style = ZR7Theme.type.rowTitle,
                                    color = ZR7Theme.tokens.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (index == queueIndex) "Playing · ${track.artist}" else track.artist,
                                    style = ZR7Theme.type.rowSubtitle,
                                    color = ZR7Theme.tokens.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            // The component's round control. A move that cannot happen is dimmed
                            // and does nothing, rather than a dead button that looks alive.
                            AuroraIconButton(
                                icon = Zr7Icons.KeyboardArrowUp,
                                contentDescription = "Move up",
                                onClick = { if (index > 0) viewModel.moveInQueue(index, index - 1) },
                                size = 32.dp,
                                tint = ZR7Theme.tokens.textMuted.copy(
                                    alpha = if (index > 0) 1f else 0.3f
                                ),
                                fill = Color.Transparent
                            )
                            AuroraIconButton(
                                icon = Zr7Icons.KeyboardArrowDown,
                                contentDescription = "Move down",
                                onClick = {
                                    if (index < queue.lastIndex) {
                                        viewModel.moveInQueue(index, index + 1)
                                    }
                                },
                                size = 32.dp,
                                tint = ZR7Theme.tokens.textMuted.copy(
                                    alpha = if (index < queue.lastIndex) 1f else 0.3f
                                ),
                                fill = Color.Transparent
                            )
                            AuroraIconButton(
                                icon = Zr7Icons.Close,
                                contentDescription = "Remove from queue",
                                onClick = { viewModel.removeFromQueue(index) },
                                size = 32.dp,
                                tint = ZR7Theme.tokens.textMuted,
                                fill = Color.Transparent
                            )
                        }
                    }
                }
            }
            // Save writes the queue out as a playlist: a real list he can open again tomorrow.
            if (showSave) {
                AlertDialog(
                    onDismissRequest = { showSave = false },
                    title = { Text("Save the queue") },
                    text = {
                        Column {
                            Text(
                                if (queue.size == 1) "One song becomes a playlist."
                                else "${queue.size} songs become a playlist."
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = saveName,
                                onValueChange = { saveName = it },
                                label = { Text("Playlist name") },
                                singleLine = true
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(
                            enabled = saveName.isNotBlank() && queue.isNotEmpty(),
                            onClick = {
                                viewModel.createPlaylistAndAddAll(saveName.trim(), queue.toList())
                                saveName = ""
                                showSave = false
                            }
                        ) { Text("Save") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showSave = false }) { Text("Cancel") }
                    }
                )
            }
            if (confirmClear) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { confirmClear = false },
                    title = { Text("Clear the queue?") },
                    text = {
                        Text(
                            "${queue.size} " + (if (queue.size == 1) "track" else "tracks") +
                                " will leave the queue, the track playing now stops, and nothing " +
                                "is deleted from your library."
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.clearQueue()
                                confirmClear = false
                            }
                        ) { Text("Clear") }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
                    }
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Removing what is playing moves on to the next track. The order here is the order " +
                    "the app restores when it opens again.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
    }
}

/** One of his two pills: a rounded button with a mark and a word. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.QueuePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .weight(1f)
            .clip(RoundedCornerShape(AuroraRadius.chip))
            .background(Color(0x8CFFFFFF))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Zr7Icon(icon, contentDescription = null, tint = ZR7Theme.tokens.textPrimary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
    }
}
