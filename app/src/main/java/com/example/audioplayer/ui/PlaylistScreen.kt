package com.example.audioplayer.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audioplayer.domain.SmartPlaylists

/**
 * Playlists, in the language of the concepts: a title, the create field, then one card per playlist.
 *
 * Same controls as before - the name field, the create button, the delete button on each playlist,
 * the tap that opens it - and the same two strings for the empty state and the created date.
 */
@Composable
fun PlaylistScreen(
    viewModel: MainViewModel,
    onOpenPlaylist: (Long) -> Unit = {},
    onOpenSmart: (String) -> Unit = {}
) {
    var playlistName by remember { mutableStateOf("") }
    // One flag for both doors: the plus in the header and the wide button below open the same
    // dialog, so there is no second copy of the name to keep in step.
    var showNewPlaylist by remember { mutableStateOf(false) }
    val playlists by viewModel.playlists.collectAsState()
    val playlistMessage by viewModel.playlistMessage.collectAsState()
    // A .m3u can arrive as any of these, depending on the app that wrote it, so the picker is
    // opened for all of them rather than guessing one.
    val playlistImport = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { picked -> if (picked != null) viewModel.importPlaylist(picked) }

    Column(
        modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                panelHeading("Playlists"),
                style = ZR7Theme.type.headline,
                modifier = Modifier.weight(1f).padding(start = 4.dp)
            )
            // His header carries a plus of its own, the same door as the wide button below.
            AuroraIconButton(
                icon = Zr7Icons.Add,
                contentDescription = "New playlist",
                onClick = { showNewPlaylist = true },
                size = 40.dp
            )
        }

        Spacer(Modifier.height(16.dp))
        // His board opens on one wide button, not a form left standing open on the page: the name
        // is typed in a dialog once the button is pressed, so the screen belongs to his playlists.
        AuroraGradientButton(
            text = "+  New Playlist",
            onClick = { showNewPlaylist = true },
            modifier = Modifier.fillMaxWidth().height(56.dp)
        )
        TextButton(
            onClick = {
                playlistImport.launch(
                    arrayOf("audio/x-mpegurl", "audio/mpegurl", "application/octet-stream", "text/plain")
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Import a .m3u")
        }
        playlistMessage?.let { message ->
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(top = 2.dp, start = 4.dp)
            )
        }
        if (showNewPlaylist) {
            AlertDialog(
                onDismissRequest = { showNewPlaylist = false },
                title = { Text("New playlist") },
                text = {
                    val fieldShape = RoundedCornerShape(AuroraRadius.chip)
                    Row(
                        Modifier.fillMaxWidth()
                            .clip(fieldShape)
                            .background(Color(0x66FFFFFF))
                            .border(1.dp, Color(0xCCFFFFFF), fieldShape)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = playlistName,
                            onValueChange = { playlistName = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = ZR7Theme.tokens.textPrimary
                            ),
                            cursorBrush = SolidColor(ZR7Theme.tokens.accent),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (playlistName.isEmpty()) {
                                    Text(
                                        "Playlist name",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ZR7Theme.tokens.textMuted
                                    )
                                }
                                inner()
                            }
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (playlistName.isNotBlank()) {
                                viewModel.createPlaylist(playlistName)
                                playlistName = ""
                                showNewPlaylist = false
                            }
                        }
                    ) { Text("Create") }
                },
                dismissButton = {
                    TextButton(onClick = { showNewPlaylist = false }) { Text("Cancel") }
                }
            )
        }

        Spacer(Modifier.height(18.dp))
        // Lists that build themselves, above his own: they cost nothing to keep and they are the
        // reason a playlist is worth making in the first place.
        SectionLabel("SMART LISTS")
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SmartPlaylists.Kind.values().forEach { kind ->
                val tint = when (kind) {
                    SmartPlaylists.Kind.MOST_PLAYED -> Color(0xFF7260FC)
                    SmartPlaylists.Kind.RECENTLY_ADDED -> Color(0xFF3E8BFF)
                    SmartPlaylists.Kind.NEVER_PLAYED -> Color(0xFFE0629A)
                    SmartPlaylists.Kind.TOP_RATED -> Color(0xFFF0A03C)
                    SmartPlaylists.Kind.BY_ARTIST -> Color(0xFF35A57A)
                }
                val line = when (kind) {
                    SmartPlaylists.Kind.MOST_PLAYED -> "Your most played"
                    SmartPlaylists.Kind.RECENTLY_ADDED -> "Newest in your library"
                    SmartPlaylists.Kind.NEVER_PLAYED -> "Not played yet"
                    SmartPlaylists.Kind.TOP_RATED -> "Best rated first"
                    SmartPlaylists.Kind.BY_ARTIST -> "Every artist you have"
                }
                val glyph = when (kind) {
                    SmartPlaylists.Kind.MOST_PLAYED -> Zr7Icons.PlaylistPlay
                    SmartPlaylists.Kind.RECENTLY_ADDED -> Zr7Icons.QueueMusic
                    SmartPlaylists.Kind.NEVER_PLAYED -> Zr7Icons.Search
                    SmartPlaylists.Kind.TOP_RATED -> Zr7Icons.Favorite
                    SmartPlaylists.Kind.BY_ARTIST -> Zr7Icons.Person
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(AuroraRadius.card))
                        .background(Color(0xB3FFFFFF))
                        .clickable { onOpenSmart(kind.id) }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(AuroraRadius.tile))
                            .background(tint),
                        contentAlignment = Alignment.Center
                    ) {
                        Zr7Icon(
                            glyph,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            kind.label,
                            style = ZR7Theme.type.rowTitle,
                            color = ZR7Theme.tokens.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            line,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZR7Theme.tokens.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Zr7Icon(
                        Zr7Icons.KeyboardArrowRight,
                        contentDescription = null,
                        tint = ZR7Theme.tokens.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionLabel(if (playlists.isEmpty()) "YOUR PLAYLISTS" else "YOUR PLAYLISTS · ${playlists.size}")

        if (playlists.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                "No playlists yet. Name one above and create it.",
                style = MaterialTheme.typography.bodyMedium,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                // Room for the bar: a card that slides under it with no space reads as a strip
                // that got cut off.
                contentPadding = PaddingValues(top = 6.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(playlists, key = { it.id.toString() }) { playlist ->
                    PlaylistCard(
                        name = playlist.name,
                        coverPath = playlist.coverArtUri,
                        created = "Created ${android.text.format.DateFormat.format("d MMM yyyy", playlist.createdAt)}",
                        onClick = { onOpenPlaylist(playlist.id) },
                        onDelete = { viewModel.deletePlaylist(playlist.id) }
                    )
                }
            }
        }
    }
}

/** One playlist: the tile, the name over the date, and the delete action. */
@Composable
private fun PlaylistCard(
    name: String,
    coverPath: String?,
    created: String,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(AuroraRadius.card))
            .background(Color(0xB3FFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // His own cover when he chose one, the app's placeholder when he did not. The picture is a
        // copy in the app's files, so it survives a restart and a lost picker permission.
        AuroraArtworkContainer(
            model = coverPath,
            modifier = Modifier.size(56.dp),
            corner = AuroraRadius.tile,
            contentDescription = "Playlist cover",
            seed = name
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = ZR7Theme.type.rowTitle,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                created,
                style = ZR7Theme.type.rowSubtitle,
                color = ZR7Theme.tokens.textMuted,
                maxLines = 1
            )
        }
        AuroraIconButton(
            icon = Zr7Icons.Delete,
            contentDescription = "Delete playlist",
            onClick = onDelete,
            size = 36.dp,
            tint = ZR7Theme.tokens.textMuted,
            fill = Color.Transparent
        )
    }
}

/** The small uppercase label the concepts use above each group. */
@Composable
internal fun SectionLabel(text: String) {
    Text(
        text = text,
        style = ZR7Theme.type.sectionLabel,
        fontWeight = FontWeight.Medium,
        color = ZR7Theme.tokens.textMuted,
        modifier = Modifier.padding(start = 4.dp)
    )
}

