package com.example.audioplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.lyrics.LyricsLine
import com.example.audioplayer.lyrics.LyricsRepository

/**
 * Lyrics as its own screen: the cover, the line being sung held large under it, the lines that
 * follow dimmed beneath, and the seek bar with the two corner buttons from the board.
 *
 * It reads the same [LyricsRepository] the Now Playing panel reads, so the two can never disagree
 * about which line is current - this screen adds a place to read them, it does not change how they
 * are found or timed.
 */

/** The board's lyrics page is its own gradient, lavender at the top and navy at the foot. */
private val LyricsTop = Color(0xFFCFC4EC)
private val LyricsUpper = Color(0xFFA98FCB)
private val LyricsMid = Color(0xFF5B4A93)
private val LyricsBottom = Color(0xFF15122F)

@Composable
fun LyricsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit = {},
    onOpenQueue: () -> Unit = {},
    onOpenAudioInfo: () -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember(context) { LyricsRepository.getInstance(context) }

    val playbackState by viewModel.playbackState.collectAsState()
    val positionMs by viewModel.positionMs.collectAsState()
    val durationMs by viewModel.durationMs.collectAsState()
    val queue by viewModel.queue.collectAsState()
    val queueIndex by viewModel.queueIndex.collectAsState()
    val lyrics by repository.currentLyrics.collectAsState()
    val isLoading by repository.isLoading.collectAsState()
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

    // The corner button folds the cover away, which is what the expand mark means: more room for
    // the words, nothing invented.
    var showArt by remember { mutableStateOf(true) }
    var menuOpen by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to LyricsTop,
                    0.34f to LyricsUpper,
                    0.66f to LyricsMid,
                    1f to LyricsBottom
                )
            )
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 10.dp)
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
                    tint = Color.White,
                    fill = Color.Transparent
                )
                Text(
                    "Lyrics",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.weight(1f).padding(start = 6.dp)
                )
                Box {
                    AuroraIconButton(
                        icon = Zr7Icons.MoreVert,
                        contentDescription = "More",
                        onClick = { menuOpen = true },
                        size = 40.dp,
                        tint = Color.White.copy(alpha = 0.85f),
                        fill = Color.Transparent
                    )
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Audio info") },
                            onClick = { menuOpen = false; onOpenAudioInfo() }
                        )
                        DropdownMenuItem(
                            text = { Text("Queue") },
                            onClick = { menuOpen = false; onOpenQueue() }
                        )
                    }
                }
            }

            if (showArt) {
                Spacer(Modifier.height(10.dp))
                // The cover, with the same placeholder the lists use when a track has no art.
                Box(
                    Modifier
                        .fillMaxWidth(0.55f)
                        .aspectRatio(204f / 176f)
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(13.dp))
                ) {
                    ArtworkPlaceholder(
                        track?.filePath?.ifEmpty { track.title } ?: "zr7",
                        Modifier.fillMaxSize()
                    ) {
                        Zr7Icon(
                            Zr7Icons.Album,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxSize(0.30f)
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
                Spacer(Modifier.height(26.dp))
            } else {
                Spacer(Modifier.weight(1f))
            }

            when {
                track == null -> Text(
                    "Play something and its lyrics appear here.",
                    fontSize = 15.sp,
                    color = Color.White.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                isLoading -> Text(
                    "Loading lyrics…",
                    fontSize = 15.sp,
                    color = Color.White.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                lyrics.isEmpty() -> Text(
                    "No lyrics found for this track, locally or online.",
                    fontSize = 15.sp,
                    color = Color.White.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                isSynced -> SyncedLyrics(lyrics = lyrics, positionMs = positionMs)
                else -> PlainLyrics(lyrics = lyrics)
            }

            if (showArt) {
                Spacer(Modifier.weight(1f))
            } else {
                Spacer(Modifier.weight(1f))
            }

            // Seek bar: the same position the player reports, drawn the way the board draws it.
            val total = durationMs.coerceAtLeast(1L)
            val progress = (positionMs.toFloat() / total).coerceIn(0f, 1f)
            BoxWithConstraints(Modifier.fillMaxWidth().height(22.dp)) {
                val thumb = 22.dp
                val travel = (maxWidth - thumb).coerceAtLeast(0.dp)
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.28f))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF8B5CF6), Color(0xFFC084FC))
                                )
                            )
                    )
                }
                Box(
                    Modifier
                        .offset(x = travel * progress)
                        .size(thumb)
                        .align(Alignment.CenterStart)
                        .clip(CircleShape)
                        .background(Color(0xFFB27BFF))
                )
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    formatTime(positionMs),
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${formatTime(positionMs)} / ${formatTime(durationMs)}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Text(
                    if (queue.isEmpty()) "" else "${queueIndex + 1}/${queue.size}",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AuroraIconButton(
                    icon = Zr7Icons.NowPlayingCard,
                    contentDescription = "Queue",
                    onClick = onOpenQueue,
                    size = 42.dp,
                    tint = Color.White,
                    fill = Color.White.copy(alpha = 0.12f)
                )
                AuroraIconButton(
                    icon = Zr7Icons.Expand,
                    contentDescription = if (showArt) "More lyrics" else "Show cover",
                    onClick = { showArt = !showArt },
                    size = 42.dp,
                    tint = Color.White,
                    fill = Color.White.copy(alpha = 0.12f)
                )
            }
        }
    }
}

/** The line being sung, held large, with the lines that follow it quiet underneath. */
@Composable
private fun SyncedLyrics(lyrics: List<LyricsLine>, positionMs: Long) {
    val index = lyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    val current = lyrics.getOrNull(index)
    val following = (index + 1 until minOf(lyrics.size, index + 5)).mapNotNull { lyrics.getOrNull(it) }

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (current != null) {
            Text(
                current.text.ifBlank { "♪" },
                fontSize = 24.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
        }
        if (following.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            following.forEachIndexed { position, line ->
                if (position > 0) Spacer(Modifier.height(12.dp))
                Text(
                    line.text.ifBlank { "♪" },
                    fontSize = 19.sp,
                    lineHeight = 25.sp,
                    color = Color.White.copy(alpha = 0.80f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** Plain lyrics have no timing, so they are shown as the text they are, not as a highlight. */
@Composable
private fun PlainLyrics(lyrics: List<LyricsLine>) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        lyrics.take(10).forEach { line ->
            Text(
                line.text,
                fontSize = 17.sp,
                lineHeight = 24.sp,
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    val safe = ms.coerceAtLeast(0L) / 1000
    return "%d:%02d".format(safe / 60, safe % 60)
}
