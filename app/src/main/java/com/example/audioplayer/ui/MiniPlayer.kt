package com.example.audioplayer.ui

import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.Image
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.audioplayer.domain.PlaybackState

/**
 * The bar above the navigation that follows the player.
 *
 * Same content and the same two actions as before: the whole bar opens Now Playing and the button
 * plays or pauses. It now reads as one card in the app's own language - the accent-tinted surface,
 * a 48dp rounded artwork, and the title carrying more weight than the artist.
 */
@Composable
fun MiniPlayer(viewModel: MainViewModel, onOpenNowPlaying: () -> Unit = {}) {
    val playbackState by viewModel.playbackState.collectAsState()
    val track = when (val state = playbackState) {
        is PlaybackState.Playing -> state.track
        is PlaybackState.Paused -> state.track
        is PlaybackState.Buffering -> state.track
        else -> null
    }

    // The bar slides in when something starts playing and leaves the same way, instead of the
    // bottom of the screen jumping.
    AnimatedVisibility(
        visible = track != null,
        enter = fadeIn(animationSpec = tween(180)) + expandVertically(animationSpec = tween(180)),
        exit = fadeOut(animationSpec = tween(140)) + shrinkVertically(animationSpec = tween(140))
    ) {
        if (track != null) {
            Surface(Modifier.fillMaxWidth(), color = ZR7Theme.tokens.card) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .editorialRule().playingMark(if (playbackState is PlaybackState.Playing) 1f else 0f)
                        .clip(RoundedCornerShape(editorialRadius(14.dp)))
                        // The same surface as the cards on the screen above it, rather than a
                        // tinted slab of its own.
                        .background(ZR7Theme.tokens.card)
                        .clickable(onClick = onOpenNowPlaying)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(editorialRadius(14.dp, artwork = true))),
                        contentAlignment = Alignment.Center
                    ) {
                        if (track.albumArtUri != null) {
                            Image(
                                painter = rememberAsyncImagePainter(track.albumArtUri),
                                contentDescription = "Album artwork",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            ArtworkPlaceholder(track.filePath.ifEmpty { track.title + track.artist }, Modifier.fillMaxSize()) {
                                Icon(
                                    Icons.Default.Album,
                                    contentDescription = "Album artwork",
                                    tint = ZR7Theme.tokens.textMuted
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            track.title,
                            style = ZR7Theme.type.rowTitle,
                            fontWeight = FontWeight.SemiBold,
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
                    }
                    IconButton(onClick = viewModel::togglePlayback) {
                        Icon(
                            imageVector = if (playbackState is PlaybackState.Playing) {
                                Icons.Default.Pause
                            } else {
                                Icons.Default.PlayArrow
                            },
                            contentDescription = "Play or pause",
                            tint = controlTint(playbackState is PlaybackState.Playing)
                        )
                    }
                }
            }
        }
    }
}
