package com.example.audioplayer.ui


import androidx.compose.runtime.setValue
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.audioplayer.data.AudioPermission
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.domain.Track


@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LibraryScreen(
    viewModel: MainViewModel,
    onOpenPlaylist: (Long) -> Unit = {},
    onOpenBrowse: () -> Unit = {},
    onOpenFolders: () -> Unit = {},
    onOpenBrowseTarget: (String, String) -> Unit = { _, _ -> },
    onOpenSearch: () -> Unit = {},
    // The mockup opens Home with a menu on the left; it goes to the More tab, which is where the
    // app's own menu lives.
    onOpenMore: () -> Unit = {}
) {
    // His own switch: off means no sleeves anywhere, including the row artwork.
    val showAlbumArt by viewModel.showAlbumArt.collectAsState()

    val tracks by viewModel.tracks.collectAsState()
    val visibleTracks by viewModel.visibleTracks.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val sortOrder by viewModel.sortOrder.collectAsState()
    val playlistMatches by viewModel.playlistMatches.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val playlistMessage by viewModel.playlistMessage.collectAsState()
    // The home bar's three-dot menu.
    var homeMenuOpen by remember { mutableStateOf(false) }
    var addTargets by remember { mutableStateOf<List<com.example.audioplayer.domain.Track>?>(null) }
    // Picking several rows at once: a long press starts it, a tap adds or drops one, and the
    // bar above the list does the one thing it is for.
    var selecting by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<Long>() }
    var newPlaylistName by remember { mutableStateOf("") }
    var reviewingMissing by remember { mutableStateOf(false) }
    val favouritesOnly by viewModel.favouritesOnly.collectAsState()
    val unavailableIds by viewModel.unavailableIds.collectAsState()
    val missingTracks by viewModel.missingTracks.collectAsState()
    val fileMessage by viewModel.fileMessage.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val context = LocalContext.current
    var hasAudioPermission by remember { mutableStateOf(AudioPermission.granted(context)) }


    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            viewModel.scanLibrary()
        }
    }


    // First time the screen appears with the permission already granted, read the library.
    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission) {
            viewModel.scanLibrary()
        }
    }


    // The row of the track that is loaded in the player, so the list shows what is playing.
    val playingTrackId = when (val state = playbackState) {
        is PlaybackState.Playing -> state.track.id
        is PlaybackState.Paused -> state.track.id
        is PlaybackState.Buffering -> state.track.id
        else -> null
    }


    Surface(Modifier.fillMaxSize(), color = Color.Transparent) {
        Box(Modifier.fillMaxSize()) {
            // The sky behind the top of the page: drawn in the app from his own palette, never a
            // sourced photograph, and kept low-contrast so the greeting stays readable on it.
            Zr7SkyArt(Modifier.fillMaxWidth().height(240.dp).align(Alignment.TopCenter))
            Column(Modifier.fillMaxSize()) {
                // The board's home top: the greeting is type on the page, then the library as one
                // card, then the four ways into it. Nothing here is a white box on a purple page.
                Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
                    // The mockup's order: a menu on the left, the two actions on the right, and
                    // the greeting under them as type on the page.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // The mockup opens Home with a hamburger, not an overflow: three lines.
                        IconButton(onClick = onOpenMore) {
                            Icon(
                                Icons.Filled.Menu,
                                contentDescription = "Menu",
                                tint = ZR7Theme.tokens.textPrimary
                            )
                        }
                        Box(Modifier.weight(1f))
                        AuroraIconButton(
                            icon = Zr7Icons.Search,
                            contentDescription = "Search",
                            onClick = onOpenSearch,
                            size = 40.dp,
                            fill = Color.Transparent
                        )
                        // His top right is search then a three-dot menu. Scan lives inside it, so
                        // the action is still there without a third glyph in the bar.
                        Box {
                            AuroraIconButton(
                                icon = Zr7Icons.MoreVert,
                                contentDescription = "More",
                                onClick = { homeMenuOpen = true },
                                size = 40.dp,
                                fill = Color.Transparent
                            )
                            DropdownMenu(
                                expanded = homeMenuOpen,
                                onDismissRequest = { homeMenuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Scan music") },
                                    onClick = {
                                        homeMenuOpen = false
                                        if (hasAudioPermission) {
                                            viewModel.scanLibrary()
                                        } else {
                                            permissionLauncher.launch(AudioPermission.required())
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Open menu") },
                                    onClick = { homeMenuOpen = false; onOpenMore() }
                                )
                            }
                        }
                    }
                    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(greetingForNow(), style = ZR7Theme.type.headline)
                            // His greeting carries a small flame: a breath in the line, not an
                            // illustration.
                            Text(
                                "\uD83D\uDC4B",
                                fontSize = 21.sp,
                                modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                            )
                        }
                        Text(
                            if (tracks.isEmpty()) "Let's find your music" else "Let's play something great!",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp),
                            color = ZR7Theme.tokens.textPrimary.copy(alpha = 0.78f),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    // The hero: his loudest card. A saturated blue-violet panel with the app's
                    // tile bright at the left and white ink on it; the photograph slot fills the
                    // card once he says which picture, and until then the card's own light stands
                    // in it, so nothing is invented.
                    val heroShape = Zr7Tokens.cardShape
                    Box(
                        Modifier.fillMaxWidth().padding(top = 40.dp).height(90.dp)
                            .shadow(
                                elevation = 20.dp,
                                shape = heroShape,
                                clip = false,
                                ambientColor = Color(0x3D2B2E8F),
                                spotColor = Color(0x552B2E8F)
                            )
                            .clip(heroShape)
                            .background(
                                // The mockup's library banner: the darkest surface in the app,
                                // with the app's own tile bright at its left.
                                // Glass, not paint: his banner lets the dusk through, so the card
                                // is the banner colour laid over the sky at a little under full
                                // strength, with the light gathering to the right.
                                Brush.linearGradient(
                                    listOf(
                                        Zr7Tokens.libraryBanner.copy(alpha = 0.90f),
                                        Zr7Tokens.libraryBanner.copy(alpha = 0.82f),
                                        Color(0xFF16214A).copy(alpha = 0.88f)
                                    )
                                ),
                                heroShape
                            )
                            .border(1.dp, Color(0x40FFFFFF), heroShape)
                            .clickable(onClick = onOpenBrowse)
                    ) {
                        // The photograph slot: fills the card, and stays empty until he names the
                        // picture. The light gathers to the right, where the image's sky would be.
                        Box(
                            Modifier.matchParentSize().background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0x00FFFFFF),
                                        Color(0x14FFFFFF),
                                        Color(0x33FFFFFF)
                                    )
                                )
                            )
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // His music tile: a bright blue rounded square with a white note, the
                            // loudest small thing in the card.
                            Box(
                                Modifier.size(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF5EA9FC), Color(0xFF3E7BFA))
                                        ),
                                        RoundedCornerShape(16.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Zr7Icons.LibraryMusic,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(
                                    "Your Music",
                                    style = ZR7Theme.type.rowTitle,
                                    color = Color.White
                                )
                                Text(
                                    if (tracks.isEmpty()) "Nothing scanned yet"
                                    else "${tracks.size} songs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xE6FFFFFF)
                                )
                            }
                            // His chevron sits inside a pale disc, the card's one round button.
                            Box(
                                Modifier.size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x2EFFFFFF)),
                                contentAlignment = Alignment.Center
                            ) {
                                Zr7Icon(
                                    Zr7Icons.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    AuroraSectionHeader(
                        "Quick Access",
                        modifier = Modifier.padding(top = 20.dp),
                        large = true
                    )
                    Row(
                        Modifier.fillMaxWidth().padding(top = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // His tiles carry a colour each, not one accent four times.
                        QuickTile("Artists", Zr7Icons.PersonFilled, Color(0xFF2F6BFF)) {
                            onOpenBrowseTarget(SEARCH_ARTIST, "")
                        }
                        QuickTile("Albums", Zr7Icons.AlbumFilled, Color(0xFF6A3BFF)) {
                            onOpenBrowseTarget(SEARCH_ALBUM, "")
                        }
                        QuickTile("Genres", Zr7Icons.GenreFilled, Color(0xFFF5761E), onOpenBrowse)
                        QuickTile("Folders", Zr7Icons.FolderFilled, Color(0xFFFEC14A), onOpenFolders)
                    }
                }




                // The count of rows whose file is not there, so a missing row in a folder he does
                // not open is still noticed rather than quietly accumulating.
                if (missingTracks.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (missingTracks.size == 1) {
                                "1 file not found"
                            } else {
                                missingTracks.size.toString() + " files not found"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = ZR7Theme.tokens.accent,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { reviewingMissing = true }) { Text("Review") }
                    }
                }


                // What the last look for a missing file found. Shown until he closes it, because
                // "not found" is an answer he may want to read twice.
                fileMessage?.let { message ->
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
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





                if (selecting) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (selectedIds.size == 1) "1 selected" else selectedIds.size.toString() + " selected",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { addTargets = tracks.filter { it.id in selectedIds } },
                            enabled = selectedIds.isNotEmpty()
                        ) { Text("Add to playlist") }
                        TextButton(onClick = {
                            selecting = false
                            selectedIds.clear()
                        }) { Text("Cancel") }
                    }
                }

                AuroraSectionHeader(
                    "Recently Played",
                    modifier = Modifier.padding(
                        start = 20.dp,
                        end = 20.dp,
                        // Measured off the crop: 45dp from the tile labels up to this header.
                        top = 45.dp,
                        bottom = 2.dp
                    ),
                    action = "See All",
                    large = true,
                    onAction = {
                        viewModel.setSearchQuery("")
                        if (favouritesOnly) viewModel.toggleFavouritesOnly()
                    }
                )

                // Which of the four states the screen is in, so the change from the loading rows
                // to the list changes over instead of cutting.
                val libraryState = when {
                    isLoading -> LibraryState.LOADING
                    tracks.isEmpty() -> LibraryState.EMPTY
                    visibleTracks.isEmpty() && playlistMatches.isEmpty() && searchResults.isEmpty ->
                        LibraryState.NO_MATCHES
                    else -> LibraryState.LIST
                }
                Crossfade(
                    targetState = libraryState,
                    animationSpec = tween(
                        Motion.durationMs(Motion.TRACK_CHANGE_MS, rememberMotionEnabled())
                    ),
                    label = "library-state"
                ) { shownState ->
                    when (shownState) {
                        LibraryState.LOADING -> SkeletonRows()
                        LibraryState.EMPTY -> EmptyState(hasAudioPermission)
                        LibraryState.NO_MATCHES ->
                            NoMatchesState(favouritesOnly, searchQuery)
                        LibraryState.LIST -> LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            // The search box reaches the whole library now, so an album, an artist
                            // or a folder he typed is one tap away instead of a screen he has to find.
                            if (searchResults.albums.isNotEmpty()) {
                                item(key = "search-albums") { SearchGroupHeading("ALBUMS") }
                                items(searchResults.albums, key = { "search-album-${it.key}" }) { album ->
                                    SearchGroupRow(
                                        title = album.album,
                                        subtitle = album.artist + " · " + album.trackCount + " tracks",
                                        onClick = { onOpenBrowseTarget(SEARCH_ALBUM, album.key) }
                                    )
                                }
                            }
                            if (searchResults.artists.isNotEmpty()) {
                                item(key = "search-artists") { SearchGroupHeading("ARTISTS") }
                                items(searchResults.artists, key = { "search-artist-${it.artist}" }) { artist ->
                                    SearchGroupRow(
                                        title = artist.artist,
                                        subtitle = artist.trackCount.toString() + " tracks",
                                        onClick = { onOpenBrowseTarget(SEARCH_ARTIST, artist.artist) }
                                    )
                                }
                            }
                            if (searchResults.folders.isNotEmpty()) {
                                item(key = "search-folders") { SearchGroupHeading("FOLDERS") }
                                items(searchResults.folders, key = { "search-folder-${it.path}" }) { folder ->
                                    SearchGroupRow(
                                        title = folder.name,
                                        subtitle = folder.path,
                                        onClick = { onOpenBrowseTarget(SEARCH_FOLDER, folder.path) }
                                    )
                                }
                            }
                            // A matching playlist comes first, and opening it goes to the playlist
                            // rather than just narrowing the list he is already looking at.
                            if (playlistMatches.isNotEmpty()) {
                                item(key = "playlist-heading") {
                                    Text(
                                        "Playlists",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ZR7Theme.tokens.textMuted,
                                        modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 2.dp)
                                    )
                                }
                                items(playlistMatches, key = { "playlist-${it.id}" }) { playlist ->
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .clickable { onOpenPlaylist(playlist.id) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Zr7Icon(Zr7Icons.PlaylistPlay, contentDescription = null)
                                        Spacer(Modifier.width(12.dp))
                                        Text(playlist.name, style = MaterialTheme.typography.bodyLarge)
                                    }
                                }
                            }
                            items(visibleTracks, key = { it.id.toString() }) { track ->
                                TrackRow(
                                    track = track,
                                    showArtwork = showAlbumArt,
                                    isPlaying = track.id == playingTrackId,
                                    unavailable = track.id in unavailableIds,
                                    selected = track.id in selectedIds,
                                    selectionActive = selecting,
                                    onClick = {
                                        if (selecting) {
                                            if (track.id in selectedIds) {
                                                selectedIds.remove(track.id)
                                            } else {
                                                selectedIds.add(track.id)
                                            }
                                        } else if (track.id in unavailableIds) {
                                            viewModel.locateTrack(track)
                                        } else {
                                            viewModel.playTrack(track)
                                        }
                                    },
                                    onLongClick = {
                                        selecting = true
                                        if (track.id !in selectedIds) selectedIds.add(track.id)
                                    },
                                    onToggleFavourite = { viewModel.toggleFavourite(track) },
                                    onPlayNext = { viewModel.playNext(track) },
                                    onAddToPlaylist = { addTargets = listOf(track) },
                                    onRate = { stars -> viewModel.setRating(track, stars) },
                                    onLocate = { viewModel.locateTrack(track) }
                                )
                            }
                        }
                    }
                }
            }
            val targets = addTargets
            if (targets != null && targets.isNotEmpty()) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = {
                        addTargets = null
                        viewModel.dismissPlaylistMessage()
                    },
                    title = {
                        Text(
                            if (targets.size == 1) {
                                "Add to playlist"
                            } else {
                                "Add " + targets.size + " to a playlist"
                            }
                        )
                    },
                    text = {
                        Column {
                            if (playlists.isEmpty()) {
                                Text("No playlists yet. Name one below.")
                            }
                            playlists.forEach { playlist ->
                                Text(
                                    playlist.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.fillMaxWidth()
                                        .clickable {
                                            viewModel.addTracksToPlaylist(targets, playlist.id)
                                            selecting = false
                                            selectedIds.clear()
                                        }
                                        .padding(vertical = 10.dp)
                                )
                            }
                            playlistMessage?.let { message ->
                                Text(
                                    message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZR7Theme.tokens.textMuted,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            androidx.compose.material3.OutlinedTextField(
                                value = newPlaylistName,
                                onValueChange = { newPlaylistName = it },
                                singleLine = true,
                                label = { Text("New playlist") },
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.createPlaylistAndAddAll(newPlaylistName, targets)
                            selecting = false
                            selectedIds.clear()
                            newPlaylistName = ""
                        }) { Text("Create and add") }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            addTargets = null
                            viewModel.dismissPlaylistMessage()
                        }) { Text("Close") }
                    }
                )
            }
            if (reviewingMissing && missingTracks.isNotEmpty()) {
                MissingTracksDialog(
                    tracks = missingTracks,
                    onRemove = {
                        viewModel.removeMissingTracks()
                        reviewingMissing = false
                    },
                    onDismiss = { reviewingMissing = false }
                )
            }
            // The scan control moved into the header row. A floating button here sat on top of the
            // last row's heart, and a list row is not something a control should ever cover.
            // The list scrolls to this edge, and a row cut by a hard line reads as a broken tile.
            // The fade is drawn over the content, inside this box, so whatever is being scrolled
            // ends in the page's own light instead of being sliced.
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(30.dp).background(
                    Brush.verticalGradient(
                        listOf(Color(0x00F8F6FE), Color(0xE6F8F6FE), Color(0xFFF8F6FE))
                    )
                )
            )
        }
    }
}


/** Title and the same count line the screen showed before, moved out of the chip row. */
@Composable
private fun LibraryHeader(
    trackCount: Int,
    visibleCount: Int,
    favouritesOnly: Boolean,
    searchQuery: String
) {
    val countLabel = when {
        trackCount == 0 -> ""
        favouritesOnly || searchQuery.isNotBlank() -> "$visibleCount of $trackCount tracks"
        else -> "$trackCount tracks"
    }
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp)) {
        Text(
            panelHeading("Library"),
            style = ZR7Theme.type.headline,
        )
        if (countLabel.isNotEmpty()) {
            Text(
                countLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}


/**
 * One track: artwork, title over artist and album, and the favourite toggle.
 *
 * The track loaded in the player is tinted and its title takes the accent colour, so the list shows
 * where the queue is without a second control.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrackRow(
    track: Track,
    showArtwork: Boolean,
    isPlaying: Boolean,
    unavailable: Boolean,
    selected: Boolean,
    selectionActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavourite: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onLocate: () -> Unit,
    onRate: (Int) -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    var ratingOpen by remember { mutableStateOf(false) }
    // The row that is playing eases its marker and its tint in and out, instead of appearing in one
    // frame. Both are state driven, so moving the playhead twice in a row starts from where the
    // last change had got to. With the system's animations off the duration is zero and the row
    // simply changes, which is the same screen without the movement.
    val motionEnabled = rememberMotionEnabled()
    val focusMs = Motion.durationMs(Motion.ROW_FOCUS_MS, motionEnabled)
    val artworkMs = Motion.durationMs(Motion.ARTWORK_MS, motionEnabled)
    val mark by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = tween(focusMs),
        label = "row-mark"
    )
    val tint by animateColorAsState(
        targetValue = if (isPlaying && ZR7Theme.design.accentRole == AccentRole.HIGHLIGHT) {
            ZR7Theme.tokens.accentSoft
        } else {
            Color.Transparent
        },
        animationSpec = tween(focusMs),
        label = "row-tint"
    )
    Row(
        modifier = Modifier.fillMaxWidth()
            .editorialRule()
            .playingMark(mark)
            .clip(RoundedCornerShape(editorialRadius(16.dp)))
            .background(tint)
            // A long press opens the row's actions. The row itself stays calm: no kebab, no heart,
            // just the sleeve, the title, the artist and the length.
            .combinedClickable(onClick = onClick, onLongClick = { menuOpen = true })
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The same cover fade Now Playing has, carried into the list: a cover arriving, or one
        // track giving way to the next, changes over rather than snapping. Keyed on the cover
        // itself, so nothing fades when the row is merely re-read.
        // Off, the row keeps its shape and its spacing and simply drops the sleeve.
        if (showArtwork) {
        Crossfade(
            targetState = track.albumArtUri,
            animationSpec = tween(artworkMs),
            label = "row-artwork",
            modifier = Modifier
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(editorialRadius(14.dp, artwork = true)),
                    clip = false,
                    ambientColor = Color(0x334C1D95),
                    spotColor = Color(0x4D6D28D9)
                )
                .size(65.dp)
                .clip(RoundedCornerShape(editorialRadius(14.dp, artwork = true)))
                // A lit edge on the sleeve, so a flat cover still reads as a tile with depth.
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(Color(0x66FFFFFF), Color(0x1AFFFFFF))
                    ),
                    RoundedCornerShape(editorialRadius(14.dp, artwork = true))
                )
        ) { cover ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (cover != null) {
                    Image(
                        painter = rememberAsyncImagePainter(cover),
                        contentDescription = "Album artwork",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    ArtworkPlaceholder(
                        track.filePath.ifEmpty { track.title + track.artist },
                        Modifier.fillMaxSize()
                    ) {
                        Icon(
                            Zr7Icons.Album,
                            contentDescription = "Album artwork",
                            tint = ZR7Theme.tokens.textMuted
                        )
                    }
                }
            }
        }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                style = ZR7Theme.type.rowTitle,
                fontWeight = FontWeight.Bold,
                color = if (isPlaying) ZR7Theme.tokens.accent else ZR7Theme.tokens.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (track.rating > 0) {
                    "${track.artist} · ${track.album} · " + "★".repeat(track.rating)
                } else {
                    "${track.artist} · ${track.album}"
                },
                style = ZR7Theme.type.rowSubtitle,
                color = ZR7Theme.tokens.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
            if (unavailable) MissingFileMark()
        }
        if (selectionActive) {
            Icon(
                imageVector = if (selected) Zr7Icons.CheckCircle else Zr7Icons.RadioButtonUnchecked,
                contentDescription = if (selected) "Picked" else "Not picked",
                tint = if (selected) ZR7Theme.tokens.accent else ZR7Theme.tokens.textMuted
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            trackLength(track.durationMs),
            style = MaterialTheme.typography.labelSmall,
            color = ZR7Theme.tokens.textMuted,
            modifier = Modifier.padding(start = 6.dp)
        )
        Box {
            // No button here: the menu is what a long press on the row opens.
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                if (unavailable) {
                    MissingFileLocateItem {
                        menuOpen = false
                        onLocate()
                    }
                }
                DropdownMenuItem(
                    text = { Text("Play next") },
                    onClick = {
                        menuOpen = false
                        onPlayNext()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Add to playlist") },
                    onClick = {
                        menuOpen = false
                        onAddToPlaylist()
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (track.rating > 0) "Rating: " + track.rating + " of 5" else "Rate this track") },
                    onClick = {
                        menuOpen = false
                        ratingOpen = true
                    }
                )
                // The two things that used to sit on the row live here now, so the row is quiet and
                // nothing it could do before is gone.
                DropdownMenuItem(
                    text = {
                        Text(if (track.isFavorite) "Remove from favourites" else "Add to favourites")
                    },
                    onClick = {
                        menuOpen = false
                        onToggleFavourite()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Select several") },
                    onClick = {
                        menuOpen = false
                        onLongClick()
                    }
                )
            }
        }
    }
    // The rating is his own, kept on the track, and clearing it puts the track back to unrated.
    if (ratingOpen) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { ratingOpen = false },
            title = { Text("Rate this track") },
            text = {
                Column {
                    Text(
                        track.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZR7Theme.tokens.textMuted
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        (1..5).forEach { stars ->
                            TextButton(onClick = {
                                onRate(stars)
                                ratingOpen = false
                            }) {
                                Text(if (stars <= track.rating) "★" else "☆")
                            }
                        }
                    }
                    if (track.rating > 0) {
                        TextButton(onClick = {
                            onRate(0)
                            ratingOpen = false
                        }) { Text("Clear rating") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { ratingOpen = false }) { Text("Close") }
            }
        )
    }
}


/** The small uppercase label above one group of search results. */
@Composable
private fun SearchGroupHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = ZR7Theme.tokens.textMuted,
        modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 2.dp)
    )
}

/** One album, artist or folder the search found, and the tap that opens it where it lives. */
@Composable
private fun SearchGroupRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** What a search result points at, so Browse opens the right level. */
internal const val SEARCH_ALBUM = "album"
internal const val SEARCH_ARTIST = "artist"
internal const val SEARCH_FOLDER = "folder"


/**
 * The library's loading state: rows in the shape of the real ones, breathing gently, so the screen
 * holds its layout instead of flashing a spinner in the middle of nothing.
 */
@Composable
private fun SkeletonRows() {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.62f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 900), RepeatMode.Reverse),
        label = "skeletonAlpha"
    )
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Spacer(Modifier.height(6.dp))
        repeat(9) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(editorialRadius(14.dp, artwork = true)))
                        .background(ZR7Theme.tokens.elevated.copy(alpha = alpha))
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Box(
                        Modifier.fillMaxWidth(0.62f).height(14.dp).clip(RoundedCornerShape(7.dp))
                            .background(ZR7Theme.tokens.elevated.copy(alpha = alpha))
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier.fillMaxWidth(0.38f).height(10.dp).clip(RoundedCornerShape(5.dp))
                            .background(ZR7Theme.tokens.elevated.copy(alpha = alpha * 0.8f))
                    )
                }
            }
        }
    }
}


@Composable
private fun EmptyState(hasAudioPermission: Boolean) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = if (hasAudioPermission) {
                "No tracks found on this device yet. Tap the button to scan again."
            } else {
                "No tracks found. Grant audio access and scan your library."
            },
            style = MaterialTheme.typography.bodyLarge
        )
    }
}


@Composable
private fun NoMatchesState(favouritesOnly: Boolean, searchQuery: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = when {
                favouritesOnly && searchQuery.isNotBlank() ->
                    "No favourites match \"$searchQuery\"."
                favouritesOnly -> "No favourites yet. Tap the heart on a track to add one."
                else -> "Nothing matches \"$searchQuery\"."
            },
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

/**
 * The four things the library can be showing. The screen changes over between them instead of
 * cutting, so the loading rows give way to the list rather than blinking out.
 */
private enum class LibraryState { LOADING, EMPTY, NO_MATCHES, LIST }


/** The greeting the board opens with, taken from the clock rather than fixed. */
private fun greetingForNow(): String {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
}

/** One of the four ways in: a light tile with its name under it. */
@Composable
private fun QuickTile(
    name: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    glyph: Color,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // The mockup's tiles are glass with a filled, coloured mark, not white squares.
        val tileShape = RoundedCornerShape(20.dp)
        Box(
            Modifier.size(65.dp)
                .shadow(
                    elevation = 10.dp,
                    shape = tileShape,
                    clip = false,
                    ambientColor = Zr7Tokens.glassShadow,
                    spotColor = Zr7Tokens.glassShadow
                )
                .clip(tileShape)
                .background(Color(0xF2FFFFFF), tileShape)
                .border(1.dp, Zr7Tokens.glassBorder, tileShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = name, tint = glyph, modifier = Modifier.size(40.dp))
        }
        Text(
            name,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = ZR7Theme.tokens.textPrimary,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

/** A track's length as minutes and seconds, the way the board writes it. */
private fun trackLength(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    return (totalSeconds / 60L).toString() + ":" + (totalSeconds % 60L).toString().padStart(2, '0')
}
