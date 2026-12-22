package com.example.audioplayer.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.audioplayer.domain.SmartPlaylists

/**
 * His playlists, and the lists that build themselves.
 *
 * The screen opens on his playlists because that is what it is called. The smart lists sit under
 * them: they are a feature his board does not have, and putting them first pushed the thing he came
 * for below the fold.
 */
@Composable
fun PlaylistScreen(
    viewModel: MainViewModel,
    onOpenPlaylist: (Long) -> Unit = {},
    onOpenSmart: (String) -> Unit = {}
) {
    var playlistName by remember { mutableStateOf("") }
    var playlistEmoji by remember { mutableStateOf(PlaylistEmoji.DEFAULT) }
    // One flag for both doors: the plus in the header and the wide button below open the same
    // dialog, so there is no second copy of the name to keep in step.
    var showNewPlaylist by remember { mutableStateOf(false) }
    // Deleting a playlist is not something a mistap on a card should do, so the card asks first.
    var pendingDelete by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteName by remember { mutableStateOf("") }
    val playlists by viewModel.playlists.collectAsState()
    val counts by viewModel.playlistCounts.collectAsState()
    val playlistMessage by viewModel.playlistMessage.collectAsState()
    var headerMenuOpen by remember { mutableStateOf(false) }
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
            // His header carries a plus and a three-dot, the same door as the wide button below.
            AuroraIconButton(
                icon = Zr7Icons.Add,
                contentDescription = "New playlist",
                onClick = { showNewPlaylist = true },
                size = 40.dp
            )
            // The import lives in the header's menu now, so the page opens on his one wide button
            // and the list, with no stray link between them.
            Box {
                AuroraIconButton(
                    icon = Zr7Icons.MoreVert,
                    contentDescription = "More",
                    onClick = { headerMenuOpen = true },
                    size = 40.dp
                )
                DropdownMenu(
                    expanded = headerMenuOpen,
                    onDismissRequest = { headerMenuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Import a .m3u") },
                        onClick = {
                            headerMenuOpen = false
                            playlistImport.launch(
                                arrayOf(
                                    "audio/x-mpegurl",
                                    "audio/mpegurl",
                                    "application/octet-stream",
                                    "text/plain"
                                )
                            )
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("New playlist") },
                        onClick = { headerMenuOpen = false; showNewPlaylist = true }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            // Room for the bar: a card that slides under it with no space reads as a strip that
            // got cut off.
            contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                // His board opens on one wide button, not a form left standing open on the page.
                AuroraGradientButton(
                    text = "+  New Playlist",
                    onClick = { showNewPlaylist = true },
                    modifier = Modifier.fillMaxWidth().height(62.dp)
                )
            }
            playlistMessage?.let { message ->
                item {
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZR7Theme.tokens.textMuted,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }


            if (playlists.isEmpty()) {
                item {
                    Text(
                        "No playlists yet. Name one above and create it.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZR7Theme.tokens.textMuted,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp)
                    )
                }
            } else {
                items(playlists, key = { it.id.toString() }) { playlist ->
                    PlaylistCard(
                        name = playlist.name,
                        coverPath = playlist.coverArtUri,
                        emoji = playlist.emoji,
                        songs = counts[playlist.id] ?: 0,
                        onClick = { onOpenPlaylist(playlist.id) },
                        onLongPress = {
                            pendingDelete = playlist.id
                            pendingDeleteName = playlist.name
                        },
                        onMenu = {
                            pendingDelete = playlist.id
                            pendingDeleteName = playlist.name
                        }
                    )
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
            item { SectionLabel("SMART LISTS") }

            items(SmartPlaylists.Kind.values().toList()) { kind ->
                SmartListCard(kind = kind, onClick = { onOpenSmart(kind.id) })
            }
        }
    }

    if (showNewPlaylist) {
        AlertDialog(
            onDismissRequest = { showNewPlaylist = false },
            title = { Text("New playlist") },
            text = {
                Column {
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
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Icon",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZR7Theme.tokens.textMuted
                    )
                    Spacer(Modifier.height(6.dp))
                    // The phone's own emoji font, so the icon costs the app nothing to carry.
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PlaylistEmoji.choices.forEach { choice ->
                            val chosen = choice == playlistEmoji
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(AuroraRadius.tile))
                                    .background(
                                        if (chosen) Color(0x337260FC) else Color(0x66FFFFFF)
                                    )
                                    .border(
                                        1.dp,
                                        if (chosen) ZR7Theme.tokens.accent else Color(0x33FFFFFF),
                                        RoundedCornerShape(AuroraRadius.tile)
                                    )
                                    .clickable { playlistEmoji = choice },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(choice, fontSize = 20.sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (playlistName.isNotBlank()) {
                            viewModel.createPlaylist(playlistName, playlistEmoji)
                            playlistName = ""
                            playlistEmoji = PlaylistEmoji.DEFAULT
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

    pendingDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete playlist?") },
            text = {
                Text(
                    "\"$pendingDeleteName\" and its list of songs will be removed. The songs " +
                        "themselves stay in your library."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deletePlaylist(id)
                        pendingDelete = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

/**
 * One playlist: its icon, its name and how many songs it holds.
 *
 * The delete lives behind a long press with a confirmation, not on the face of the card, because
 * one mistap there loses a playlist he built by hand.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaylistCard(
    name: String,
    coverPath: String?,
    emoji: String,
    songs: Int,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onMenu: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(AuroraRadius.card))
            .background(Color(0xB3FFFFFF))
            .combinedClickable(onClick = onClick, onLongClick = onLongPress)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            // His own cover when he chose one: a copy in the app's files, so it survives a restart
            // and a lost picker permission.
            coverPath != null -> AuroraArtworkContainer(
                model = coverPath,
                modifier = Modifier.size(56.dp),
                corner = AuroraRadius.tile,
                contentDescription = "Playlist cover",
                seed = name
            )
            // The emoji he picked, drawn from the phone's own font. Bare, not on a tile: his board
            // lets the character sit on the card, and a pale square behind it made it read boxed.
            emoji.isNotBlank() -> Box(
                Modifier.size(56.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(emoji, fontSize = 40.sp, textAlign = TextAlign.Center)
            }
            // A playlist made before there were icons: the app's own coloured tile.
            else -> Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(AuroraRadius.tile))
                    .background(ZR7Theme.tokens.accent),
                contentAlignment = Alignment.Center
            ) {
                Zr7Icon(
                    Zr7Icons.PlaylistPlay,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.3).sp
                ),
                color = ZR7Theme.tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (songs == 1) "(1 song)" else "($songs songs)",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp),
                color = ZR7Theme.tokens.textPrimary.copy(alpha = 0.80f),
                maxLines = 1
            )
        }
        // His rows end in a three-dot, which opens the same actions a long press does.
        Box(
            Modifier.size(32.dp).clip(RoundedCornerShape(50)).clickable(onClick = onMenu),
            contentAlignment = Alignment.Center
        ) {
            Zr7Icon(
                Zr7Icons.MoreVert,
                contentDescription = "Playlist actions",
                tint = ZR7Theme.tokens.textMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** One list that builds itself: a coloured glyph tile, its name and one line saying what it is. */
@Composable
private fun SmartListCard(kind: SmartPlaylists.Kind, onClick: () -> Unit) {
    val tint = when (kind) {
        SmartPlaylists.Kind.MOST_PLAYED -> Color(0xFF7260FC)
        SmartPlaylists.Kind.RECENTLY_ADDED -> Color(0xFF3E8BFF)
        SmartPlaylists.Kind.NEVER_PLAYED -> Color(0xFFE0629A)
        SmartPlaylists.Kind.TOP_RATED -> Color(0xFFF0A03C)
        SmartPlaylists.Kind.BY_ARTIST -> Color(0xFF35A57A)
    }
    val glyph = when (kind) {
        SmartPlaylists.Kind.MOST_PLAYED -> Zr7Icons.PlaylistPlay
        SmartPlaylists.Kind.RECENTLY_ADDED -> Zr7Icons.QueueMusic
        SmartPlaylists.Kind.NEVER_PLAYED -> Zr7Icons.Search
        SmartPlaylists.Kind.TOP_RATED -> Zr7Icons.Favorite
        SmartPlaylists.Kind.BY_ARTIST -> Zr7Icons.Person
    }
    val line = when (kind) {
        SmartPlaylists.Kind.MOST_PLAYED -> "Your most played"
        SmartPlaylists.Kind.RECENTLY_ADDED -> "Newest in your library"
        SmartPlaylists.Kind.NEVER_PLAYED -> "Not played yet"
        SmartPlaylists.Kind.TOP_RATED -> "Best rated first"
        SmartPlaylists.Kind.BY_ARTIST -> "Every artist you have"
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AuroraRadius.card))
            .background(Color(0xB3FFFFFF))
            .clickable(onClick = onClick)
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

/**
 * The small muted heading that opens a section.
 *
 * It lives here because this screen and the playlist detail screen are the two places that use it;
 * replacing this file once dropped it and took the detail screen down with it.
 */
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
