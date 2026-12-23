package com.example.audioplayer.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audioplayer.domain.LibraryBrowse
import com.example.audioplayer.domain.LibrarySearch
import com.example.audioplayer.domain.Track

/**
 * The library by album, by artist and by folder, instead of one long list.
 *
 * Every level ends in the same thing: a list of tracks he can tap, which plays inside that list so
 * next and previous stay inside the album, artist or folder he opened.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit = {},
    openKind: String? = null,
    openValue: String? = null,
    // Opens straight on the folder list. The screen's own chips still switch modes; this only
    // decides which one is showing when it arrives, so the capture harness can photograph it.
    startOnFolders: Boolean = false
) {
    val tracks by viewModel.tracks.collectAsState()
    val sortOrder by viewModel.sortOrder.collectAsState()
    val favouritesOnly by viewModel.favouritesOnly.collectAsState()
    val unavailableIds by viewModel.unavailableIds.collectAsState()
    val fileMessage by viewModel.fileMessage.collectAsState()
    var mode by remember {
        mutableStateOf(if (startOnFolders) BrowseMode.FOLDERS else BrowseMode.ALBUMS)
    }
    var openAlbum by remember { mutableStateOf<LibraryBrowse.AlbumGroup?>(null) }
    var openArtist by remember { mutableStateOf<LibraryBrowse.ArtistGroup?>(null) }
    var openFolder by remember { mutableStateOf<LibraryBrowse.FolderNode?>(null) }

    val albums = remember(tracks) { LibraryBrowse.albums(tracks) }
    val artists = remember(tracks) { LibraryBrowse.artists(tracks) }
    val folders = remember(tracks) { LibraryBrowse.folders(tracks) }

    // Arriving from a search result: open the album, artist or folder it named, once the library has
    // arrived. A name that is no longer in the library simply lands on the browse list instead of
    // opening something that is not there.
    LaunchedEffect(openKind, openValue, tracks) {
        // The kind alone decides which list to show, so a caller that names a kind without an
        // item (the Quick Access tiles) still lands on that list instead of the default one.
        when (openKind) {
            SEARCH_ALBUM -> mode = BrowseMode.ALBUMS
            SEARCH_ARTIST -> mode = BrowseMode.ARTISTS
            SEARCH_FOLDER -> mode = BrowseMode.FOLDERS
        }
        if (openKind == null || openValue.isNullOrBlank() || tracks.isEmpty()) return@LaunchedEffect
        when (openKind) {
            SEARCH_ALBUM -> {
                openAlbum = albums.firstOrNull { it.key == openValue || it.album == openValue }
                mode = BrowseMode.ALBUMS
            }
            SEARCH_ARTIST -> {
                openArtist = artists.firstOrNull { it.artist == openValue }
                mode = BrowseMode.ARTISTS
            }
            SEARCH_FOLDER -> {
                openFolder = LibrarySearch.allFolders(folders).firstOrNull { it.path == openValue }
                mode = BrowseMode.FOLDERS
            }
        }
    }

    fun goUp() {
        when {
            openAlbum != null && openArtist != null -> openAlbum = null
            openAlbum != null -> openAlbum = null
            openArtist != null -> openArtist = null
            openFolder != null -> openFolder = null
            else -> onBack()
        }
    }

    Surface(Modifier.fillMaxSize(), color = ZR7Theme.tokens.page) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    when {
                        openAlbum != null -> openAlbum?.album.orEmpty()
                        openArtist != null -> openArtist?.artist.orEmpty()
                        openFolder != null -> openFolder?.name.orEmpty()
                        else -> "Browse"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                TextButton(onClick = { goUp() }) { Text("Back") }
            }

            // Sort and filter live here now. Home is the greeting, the hero, the tiles and what was
            // played; the same controls sit one screen along, so taking the row off home lost
            // nothing. They are hidden for folders: none of them mean anything above a folder list.
            val showingFolders = openFolder != null ||
                (openAlbum == null && openArtist == null && mode == BrowseMode.FOLDERS)
            if (!showingFolders) FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = favouritesOnly,
                    onClick = viewModel::toggleFavouritesOnly,
                    label = { Text("Favourites") }
                )
                com.example.audioplayer.domain.LibrarySort.Order.values().forEach { order ->
                    FilterChip(
                        selected = sortOrder == order,
                        onClick = { viewModel.setSortOrder(order) },
                        label = { Text(order.label) }
                    )
                }
            }

            // What the last look for a missing file found, where he is looking at that track.
            fileMessage?.let { message ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZR7Theme.tokens.textMuted,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = viewModel::dismissFileMessage) { Text("Close") }
                }
            }

            val album = openAlbum
            val artist = openArtist
            val folder = openFolder
            val level: BrowseLevel = when {
                album != null -> BrowseLevel.Album(album)
                artist != null -> BrowseLevel.Artist(artist)
                folder != null -> BrowseLevel.Folder(folder)
                else -> BrowseLevel.Root(mode)
            }
            // Moving between the levels of the browser, and switching between albums, artists and
            // folders, changes over instead of cutting. The key is the level and not its contents,
            // so a rescan that rebuilds a group does not set the transition running again, and a
            // fast hand on Back and into another album starts from wherever the last change was.
            Crossfade(
                targetState = level,
                animationSpec = tween(
                    Motion.durationMs(Motion.TRACK_CHANGE_MS, rememberMotionEnabled())
                ),
                label = "browse-level"
            ) { shown ->
                when (shown) {
                    is BrowseLevel.Album -> TrackList(shown.group.tracks, viewModel, unavailableIds)
                    is BrowseLevel.Artist -> AlbumList(shown.group.albums, onOpen = { openAlbum = it })
                    is BrowseLevel.Folder -> FolderContents(
                        shown.node,
                        onOpenFolder = { openFolder = it },
                        viewModel = viewModel,
                        unavailableIds = unavailableIds
                    )
                    is BrowseLevel.Root -> {
                        // A Column, not the Crossfade's own Box: the mode row and the list were
                        // drawn on top of each other, which put the first folder under the tabs.
                        // The root path chip floats over the bottom of the list, as his does.
                        Box(Modifier.fillMaxSize()) {
                        Column(Modifier.fillMaxSize()) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BrowseMode.values().forEach { candidate ->
                                TextButton(onClick = { mode = candidate }) {
                                    Text(
                                        candidate.label,
                                        fontWeight = if (mode == candidate) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        }
                                    )
                                }
                            }
                        }
                        when (shown.mode) {
                            BrowseMode.ALBUMS -> AlbumList(albums, onOpen = { openAlbum = it })
                            BrowseMode.ARTISTS -> ArtistList(artists, onOpen = { openArtist = it })
                            BrowseMode.FOLDERS -> FolderList(folders, onOpen = { openFolder = it })
                        }
                        }
                        if (showingFolders) {
                            Box(Modifier.align(Alignment.BottomCenter)) { RootPathChip() }
                        }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The device's music root, the way his board carries it: a chip at the bottom of the folder list.
 *
 * It is the folder every one of his folders sits under, read from the platform rather than typed
 * in, so it says the truth about where his music is.
 */
@Composable
private fun RootPathChip() {
    val root = remember {
        runCatching { android.os.Environment.getExternalStorageDirectory().absolutePath }
            .getOrDefault("/storage/emulated/0")
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(AuroraRadius.chip))
            .background(Color(0xB3FFFFFF))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Zr7Icon(
            Zr7Icons.Folder,
            contentDescription = null,
            tint = ZR7Theme.tokens.textMuted,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            root,
            style = ZR7Theme.type.rowTitle,
            color = ZR7Theme.tokens.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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

/**
 * Which level of the browser is showing, carrying the thing it shows.
 *
 * It carries the data rather than a key because a Crossfade draws the outgoing level while the new
 * one arrives, and drawing it needs the old tracks. Equality is by identity alone, so an update to
 * the library that rebuilds a group does not count as moving to a different level.
 */
private sealed class BrowseLevel {
    class Root(val mode: BrowseMode) : BrowseLevel() {
        override fun equals(other: Any?) = other is Root && other.mode == mode
        override fun hashCode() = mode.hashCode()
    }

    class Album(val group: LibraryBrowse.AlbumGroup) : BrowseLevel() {
        override fun equals(other: Any?) = other is Album && other.group.key == group.key
        override fun hashCode() = group.key.hashCode()
    }

    class Artist(val group: LibraryBrowse.ArtistGroup) : BrowseLevel() {
        override fun equals(other: Any?) = other is Artist && other.group.artist == group.artist
        override fun hashCode() = group.artist.hashCode()
    }

    class Folder(val node: LibraryBrowse.FolderNode) : BrowseLevel() {
        override fun equals(other: Any?) = other is Folder && other.node.path == node.path
        override fun hashCode() = node.path.hashCode()
    }
}

private enum class BrowseMode(val label: String) {
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders")
}

@Composable
private fun AlbumList(albums: List<LibraryBrowse.AlbumGroup>, onOpen: (LibraryBrowse.AlbumGroup) -> Unit) {
    if (albums.isEmpty()) {
        EmptyLine("No albums yet.")
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items(albums, key = { it.key }) { album ->
            Row(
                Modifier.fillMaxWidth().clickable { onOpen(album) }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (album.coverUri != null) {
                    CoverArt(
                        model = album.coverUri,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Icon(
                        Icons.Default.Album,
                        contentDescription = null,
                        tint = ZR7Theme.tokens.textMuted,
                        modifier = Modifier.size(56.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        album.album,
                        style = ZR7Theme.type.rowTitle,
                        color = ZR7Theme.tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${album.artist} · ${album.trackCount} tracks",
                        style = ZR7Theme.type.rowSubtitle,
                        color = ZR7Theme.tokens.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistList(artists: List<LibraryBrowse.ArtistGroup>, onOpen: (LibraryBrowse.ArtistGroup) -> Unit) {
    if (artists.isEmpty()) {
        EmptyLine("No artists yet.")
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items(artists, key = { it.artist }) { artist ->
            Row(
                Modifier.fillMaxWidth().clickable { onOpen(artist) }
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        artist.artist,
                        style = ZR7Theme.type.rowTitle,
                        color = ZR7Theme.tokens.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${artist.albums.size} albums · ${artist.trackCount} tracks",
                        style = ZR7Theme.type.rowSubtitle,
                        color = ZR7Theme.tokens.textMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderList(folders: List<LibraryBrowse.FolderNode>, onOpen: (LibraryBrowse.FolderNode) -> Unit) {
    if (folders.isEmpty()) {
        EmptyLine("No folders yet.")
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items(folders, key = { it.path }) { folder ->
            FolderRow(folder, onOpen)
        }
    }
}

@Composable
private fun FolderContents(
    folder: LibraryBrowse.FolderNode,
    onOpenFolder: (LibraryBrowse.FolderNode) -> Unit,
    viewModel: MainViewModel,
    unavailableIds: Set<Long>
) {
    var filter by remember { mutableStateOf("") }
    val shownChildren = folder.children.filter { LibrarySearch.matchesName(it.name, filter) }
    val shownTracks = LibrarySearch.narrow(folder.tracks, filter)
    Column(Modifier.fillMaxSize()) {
    // A folder can hold more tracks than one screen shows. This narrows what is listed; playing a
    // row still plays the whole folder, so next and previous stay inside it.
    OutlinedTextField(
        value = filter,
        onValueChange = { filter = it },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        label = { Text("Search this folder") }
    )
    LazyColumn(
        modifier = Modifier.fillMaxWidth().weight(1f),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items(shownChildren, key = { it.path }) { child ->
            FolderRow(child, onOpenFolder)
        }
        if (shownTracks.isNotEmpty()) {
            items(shownTracks, key = { "track-${it.id}" }) { track ->
                TrackLine(
                    track = track,
                    unavailable = track.id in unavailableIds,
                    onClick = {
                        if (track.id in unavailableIds) {
                            viewModel.locateTrack(track)
                        } else {
                            viewModel.playTrack(track, folder.tracks)
                        }
                    },
                    onLocate = { viewModel.locateTrack(track) }
                )
            }
        }
        if (shownChildren.isEmpty() && shownTracks.isEmpty() && filter.isNotBlank()) {
            item { EmptyLine("Nothing in this folder matches.") }
        }
        if (folder.children.isEmpty() && folder.tracks.isEmpty()) {
            item { EmptyLine("This folder is empty.") }
        }
    }
    }
}

@Composable
private fun FolderRow(folder: LibraryBrowse.FolderNode, onOpen: (LibraryBrowse.FolderNode) -> Unit) {
    // His board's folder rows: a folder mark in a tile, the name, the count under it, and a
    // chevron. The row still opens the folder, exactly as before.
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(AuroraRadius.card))
            .background(Color(0xB3FFFFFF))
            .clickable { onOpen(folder) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(AuroraRadius.tile))
                .background(Color(0x33F0A03C)),
            contentAlignment = Alignment.Center
        ) {
            Zr7Icon(
                Zr7Icons.Folder,
                contentDescription = null,
                tint = Color(0xFFF0A03C),
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                folder.name,
                style = ZR7Theme.type.rowTitle,
                fontWeight = FontWeight.SemiBold,
                color = ZR7Theme.tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (folder.trackCount == 1) "(1 song)" else "(${folder.trackCount} songs)",
                style = ZR7Theme.type.rowSubtitle,
                color = ZR7Theme.tokens.textMuted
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

@Composable
private fun TrackList(
    tracks: List<Track>,
    viewModel: MainViewModel,
    unavailableIds: Set<Long>
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items(tracks, key = { it.id }) { track ->
            TrackLine(
                track = track,
                unavailable = track.id in unavailableIds,
                onClick = {
                    if (track.id in unavailableIds) {
                        viewModel.locateTrack(track)
                    } else {
                        viewModel.playTrack(track, tracks)
                    }
                },
                onLocate = { viewModel.locateTrack(track) }
            )
        }
    }
}

@Composable
private fun TrackLine(
    track: Track,
    unavailable: Boolean,
    onClick: () -> Unit,
    onLocate: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                style = ZR7Theme.type.rowTitle,
                color = ZR7Theme.tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                track.artist,
                style = ZR7Theme.type.rowSubtitle,
                color = ZR7Theme.tokens.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (unavailable) MissingFileMark()
        }
        if (unavailable) {
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More actions")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    MissingFileLocateItem {
                        menuOpen = false
                        onLocate()
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLine(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = ZR7Theme.tokens.textMuted,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}
