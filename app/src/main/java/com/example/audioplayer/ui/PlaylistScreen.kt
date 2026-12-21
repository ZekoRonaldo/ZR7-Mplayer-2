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
        Text(
            panelHeading("Playlists"),
            style = ZR7Theme.type.headline,
            modifier = Modifier.padding(start = 4.dp)
        )
        Text(
            if (playlists.isEmpty()) "Nothing saved yet" else "${playlists.size} saved",
            style = MaterialTheme.typography.bodyMedium,
            color = ZR7Theme.tokens.textMuted,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
        )

        Spacer(Modifier.height(16.dp))
        AuroraGlassCard(Modifier.fillMaxWidth()) {
          Column {
            // The same glass field as Search, so a name is typed on the app's own surface rather
            // than a Material field with its own underline.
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
                                "New playlist name",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ZR7Theme.tokens.textMuted
                            )
                        }
                        inner()
                    }
                )
            }
            Spacer(Modifier.height(10.dp))
            AuroraGradientButton(
                text = "Create Playlist",
                onClick = {
                    viewModel.createPlaylist(playlistName)
                    playlistName = ""
                },
                enabled = playlistName.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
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
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
          }
        }

        Spacer(Modifier.height(18.dp))
        // Lists that build themselves, above his own: they cost nothing to keep and they are the
        // reason a playlist is worth making in the first place.
        SectionLabel("BUILT FROM WHAT YOU PLAY")
        Column(Modifier.fillMaxWidth()) {
            SmartPlaylists.Kind.values().forEach { kind ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSmart(kind.id) }
                        .padding(horizontal = 4.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // The title alone. The board's rows are a title and a count; a sentence under
                    // every one turned the list into a wall of grey.
                    Text(
                        kind.label,
                        style = ZR7Theme.type.rowTitle,
                        color = ZR7Theme.tokens.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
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
                contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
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
            .editorialRule()
            .clip(RoundedCornerShape(editorialRadius(18.dp)))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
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


