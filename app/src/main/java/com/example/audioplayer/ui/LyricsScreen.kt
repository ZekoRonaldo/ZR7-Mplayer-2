package com.example.audioplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.lyrics.LyricsLine
import com.example.audioplayer.lyrics.LyricsRepository

/**
 * Lyrics as its own screen: the cover, the line being sung held large in the middle, and the
 * transport underneath. It reads the same [LyricsRepository] the Now Playing panel reads, so the
 * two can never disagree about which line is current - this screen adds a place to read them, it
 * does not change how they are found or timed.
 */
@Composable
fun LyricsScreen(viewModel: MainViewModel, onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val repository = remember(context) { LyricsRepository(context.applicationContext) }

    val playbackState by viewModel.playbackState.collectAsState()
    val positionMs by viewModel.positionMs.collectAsState()
    val durationMs by viewModel.durationMs.collectAsState()
    val lyrics by repository.currentLyrics.collectAsState()
    val isLoading by repository.isLoading.collectAsState()
    val source by repository.lyricsSource.collectAsState()
    val isSynced by repository.isSynced.collectAsState()

    val track = when (val state = playbackState) {
        is PlaybackState.Playing -> state.track
        is PlaybackState.Paused -> state.track
        is PlaybackState.Buffering -> state.track
        else -> null
    }

    LaunchedEffect(track?.id) {
        if (track != null) repository.loadLyricsForTrack(track)
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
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
                "Lyrics",
                style = ZR7Theme.type.headline,
                color = ZR7Theme.tokens.textPrimary,
                modifier = Modifier.weight(1f).padding(start = 4.dp)
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(
            track?.title ?: "Nothing playing",
            style = ZR7Theme.type.rowTitle,
            color = ZR7Theme.tokens.textPrimary
        )
        Text(
            track?.artist.orEmpty(),
            style = ZR7Theme.type.rowSubtitle,
            color = ZR7Theme.tokens.textMuted
        )

        Spacer(Modifier.height(12.dp))
        // The cover, with the same placeholder the lists use when a track has no art.
        Box(
            Modifier
                .fillMaxWidth(0.62f)
                .aspectRatio(1f)
                .align(Alignment.CenterHorizontally)
                .clip(RoundedCornerShape(AuroraRadius.tile))
        ) {
            // The tile is the base and the cover draws over it, so a cover that cannot load
            // leaves the seeded gradient showing instead of an empty box.
            ArtworkPlaceholder(
                track?.filePath?.ifEmpty { track.title } ?: "zr7",
                Modifier.fillMaxSize()
            ) {
                Zr7Icon(
                    Zr7Icons.Album,
                    contentDescription = null,
                    tint = ZR7Theme.tokens.textMuted,
                    modifier = Modifier.fillMaxSize(0.34f)
                )
            }
            val cover = track?.albumArtUri
            if (cover != null) {
                CoverArt(
                    model = cover,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            when {
                track == null -> Text(
                    "Play something and its lyrics appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZR7Theme.tokens.textMuted,
                    textAlign = TextAlign.Center
                )
                isLoading -> Text(
                    "Loading lyrics…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZR7Theme.tokens.textMuted
                )
                lyrics.isEmpty() -> Text(
                    "No lyrics found for this track, locally or online.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZR7Theme.tokens.textMuted,
                    textAlign = TextAlign.Center
                )
                isSynced -> SyncedLyrics(lyrics = lyrics, positionMs = positionMs)
                else -> PlainLyrics(lyrics = lyrics)
            }
        }

        if (source != null && lyrics.isNotEmpty()) {
            Text(
                "Source: $source",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                textAlign = TextAlign.Center
            )
        }

        // Progress and transport: the same player the rest of the app drives, so nothing here is
        // a second playback path.
        val total = durationMs.coerceAtLeast(1L)
        val progress = (positionMs.toFloat() / total).coerceIn(0f, 1f)
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0x33FFFFFF))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(progress)
                    .fillMaxSize()
                    .background(ZR7Theme.tokens.accent)
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                formatTime(positionMs),
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            Text(
                formatTime(durationMs),
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AuroraIconButton(
                icon = Zr7Icons.SkipPrevious,
                contentDescription = "Previous",
                onClick = { viewModel.seekToPrevious() },
                size = 44.dp,
                fill = Color(0x33FFFFFF)
            )
            Spacer(Modifier.width(18.dp))
            AuroraIconButton(
                icon = if (playbackState is PlaybackState.Playing) Zr7Icons.Pause else Zr7Icons.PlayArrow,
                contentDescription = if (playbackState is PlaybackState.Playing) "Pause" else "Play",
                onClick = { viewModel.togglePlayback() },
                size = 56.dp,
                fill = ZR7Theme.tokens.accent
            )
            Spacer(Modifier.width(18.dp))
            AuroraIconButton(
                icon = Zr7Icons.SkipNext,
                contentDescription = "Next",
                onClick = { viewModel.seekToNext() },
                size = 44.dp,
                fill = Color(0x33FFFFFF)
            )
        }
    }
}

/** The line being sung, held large, with the lines either side of it quiet. */
@Composable
private fun SyncedLyrics(lyrics: List<LyricsLine>, positionMs: Long) {
    val index = lyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        listOf(index - 1, index, index + 1).forEach { position ->
            val line = lyrics.getOrNull(position) ?: return@forEach
            val current = position == index
            Text(
                line.text.ifBlank { "♪" },
                style = if (current) ZR7Theme.type.headline else MaterialTheme.typography.bodyMedium,
                color = if (current) ZR7Theme.tokens.textPrimary else ZR7Theme.tokens.textMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Plain lyrics have no timing, so they are shown as the text they are, not as a highlight. */
@Composable
private fun PlainLyrics(lyrics: List<LyricsLine>) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        lyrics.take(14).forEach { line ->
            Text(
                line.text,
                style = MaterialTheme.typography.bodyMedium,
                color = ZR7Theme.tokens.textPrimary,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    val safe = ms.coerceAtLeast(0L) / 1000
    return "%d:%02d".format(safe / 60, safe % 60)
}
