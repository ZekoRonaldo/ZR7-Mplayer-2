package com.example.audioplayer.ui


import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import coil.compose.rememberAsyncImagePainter
import com.example.audioplayer.data.AudioPermission
import com.example.audioplayer.domain.Track


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(viewModel: MainViewModel) {
    val tracks by viewModel.tracks.collectAsState()
    val visibleTracks by viewModel.visibleTracks.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val favouritesOnly by viewModel.favouritesOnly.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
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


    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = viewModel::setSearchQuery,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    singleLine = true,
                    label = { Text("Search title, artist or album") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Text("Clear", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                )
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = favouritesOnly,
                        onClick = viewModel::toggleFavouritesOnly,
                        label = { Text("Favourites") },
                        leadingIcon = {
                            Icon(
                                if (favouritesOnly) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = null
                            )
                        }
                    )
                    Text(
                        text = when {
                            tracks.isEmpty() -> ""
                            favouritesOnly || searchQuery.isNotBlank() -> "${visibleTracks.size} of ${tracks.size} tracks"
                            else -> "${tracks.size} tracks"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                when {
                    isLoading -> CenteredLoading()
                    tracks.isEmpty() -> EmptyState(hasAudioPermission)
                    visibleTracks.isEmpty() -> NoMatchesState(favouritesOnly, searchQuery)
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(visibleTracks, key = { it.id.toString() }) { track ->
                            TrackRow(
                                track = track,
                                onClick = { viewModel.playTrack(track) },
                                onToggleFavourite = { viewModel.toggleFavourite(track) }
                            )
                        }
                    }
                }
            }
            FloatingActionButton(
                onClick = {
                    if (hasAudioPermission) {
                        viewModel.scanLibrary()
                    } else {
                        permissionLauncher.launch(AudioPermission.required())
                    }
                },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            ) { Icon(Icons.Default.Add, contentDescription = "Scan music") }
        }
    }
}


@Composable
private fun TrackRow(track: Track, onClick: () -> Unit, onToggleFavourite: () -> Unit) {
    ListItem(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        headlineContent = { Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1) },
        supportingContent = { Text("${track.artist} · ${track.album}", style = MaterialTheme.typography.bodyMedium, maxLines = 1) },
        leadingContent = {
            if (track.albumArtUri != null) {
                Image(rememberAsyncImagePainter(track.albumArtUri), contentDescription = "Album artwork", modifier = Modifier.size(52.dp), contentScale = ContentScale.Crop)
            } else {
                Icon(Icons.Default.Album, contentDescription = "Album artwork", modifier = Modifier.size(52.dp))
            }
        },
        trailingContent = {
            IconButton(onClick = onToggleFavourite) {
                Icon(
                    imageVector = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (track.isFavorite) "Remove from favourites" else "Add to favourites",
                    tint = if (track.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}


@Composable
private fun CenteredLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        androidx.compose.material3.CircularProgressIndicator()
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
