package com.example.audioplayer.ui


import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.rememberAsyncImagePainter
import com.example.audioplayer.audio.ExoPlayerWrapper
import com.example.audioplayer.audio.VisualizerReader
import com.example.audioplayer.audio.waveformAmplitudes
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.domain.Track
import com.example.audioplayer.lyrics.LyricsRepository


@Composable
fun NowPlayingScreen(viewModel: MainViewModel, track: Track? = null) {
    val context = LocalContext.current
    // The visualizer needs the audio session id, which a MediaController does not expose, so it
    // keeps the in-process player the service owns. Transport and state go through the view model.
    val player = remember(context) { ExoPlayerWrapper.getInstance(context) }
    val visualizer = remember { VisualizerReader.getInstance() }
    val audioSessionId by player.audioSessionId.collectAsState()


    // Visualizer reads the audio session, which Android only allows with RECORD_AUDIO.
    var hasVisualizerPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val visualizerPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasVisualizerPermission = granted }
    LaunchedEffect(Unit) {
        if (!hasVisualizerPermission) {
            visualizerPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    val lyricsRepository = remember(context) { LyricsRepository(context.applicationContext) }


    val playbackState by viewModel.playbackState.collectAsState()
    val positionMs by viewModel.positionMs.collectAsState()
    val durationMs by viewModel.durationMs.collectAsState()
    val waveform by visualizer.waveform.collectAsState()
    val lyrics by lyricsRepository.currentLyrics.collectAsState()
    val isLyricsLoading by lyricsRepository.isLoading.collectAsState()
    val lyricsSource by lyricsRepository.lyricsSource.collectAsState()
    val isLyricsSynced by lyricsRepository.isSynced.collectAsState()
    val diagnostics by viewModel.diagnostics.collectAsState()
    val captureFrames by visualizer.frames.collectAsState()


    val currentTrack = when (val state = playbackState) {
        is PlaybackState.Playing -> state.track
        is PlaybackState.Paused -> state.track
        is PlaybackState.Buffering -> state.track
        else -> track
    }


    LaunchedEffect(currentTrack?.id) {
        if (currentTrack != null) lyricsRepository.loadLyricsForTrack(currentTrack)
        else lyricsRepository.clear()
    }


    // The session id is only real once the player has an audio track, so this attaches when it
    // appears and re-attaches when a later track reports a different one.
    LaunchedEffect(visualizer, hasVisualizerPermission, audioSessionId) {
        if (!hasVisualizerPermission) return@LaunchedEffect
        try {
            if (visualizer.bindTo(audioSessionId)) {
                visualizer.setEnabled(true)
                visualizer.startCapture()
            }
        } catch (_: RuntimeException) {
            // Visualization is optional; unsupported devices must still play audio.
        }
    }
    DisposableEffect(visualizer) {
        onDispose { visualizer.stopCapture() }
    }


    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Now Playing", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(20.dp))


        Box(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            contentAlignment = Alignment.Center
        ) {
            if (currentTrack?.albumArtUri != null) {
                Image(
                    painter = rememberAsyncImagePainter(currentTrack.albumArtUri),
                    contentDescription = "Album artwork",
                    modifier = Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(24.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(Icons.Default.Album, contentDescription = "Album artwork", modifier = Modifier.size(220.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }


        Spacer(Modifier.height(20.dp))
        Text(currentTrack?.title ?: "No track selected", style = MaterialTheme.typography.headlineSmall, maxLines = 1)
        Text(currentTrack?.artist ?: "Choose music from your library", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))


        Slider(
            value = positionMs.coerceIn(0L, durationMs.coerceAtLeast(1L)).toFloat(),
            onValueChange = { viewModel.seekTo(it.toLong()) },
            valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
            modifier = Modifier.fillMaxWidth()
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMs(positionMs), style = MaterialTheme.typography.labelSmall)
            Text(formatMs(durationMs), style = MaterialTheme.typography.labelSmall)
        }


        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            IconButton(onClick = { viewModel.seekToPrevious() }) { Icon(Icons.Default.SkipPrevious, "Previous") }
            IconButton(onClick = {
                viewModel.togglePlayback()
            }) {
                Icon(if (playbackState is PlaybackState.Playing) Icons.Default.Pause else Icons.Default.PlayArrow, "Play or pause", modifier = Modifier.size(40.dp))
            }
            IconButton(onClick = { viewModel.seekToNext() }) { Icon(Icons.Default.SkipNext, "Next") }
        }


        Card(Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("Visualizer", style = MaterialTheme.typography.titleMedium)
                VisualizerCanvas(waveform)
            }
        }


        Text(
            text = "$diagnostics mic=${if (hasVisualizerPermission) "granted" else "no"} " +
                "vis=${visualizer.attachedSessionId} frames=$captureFrames",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp)
        )


        Card(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("Lyrics", style = MaterialTheme.typography.titleMedium)
                lyricsSource?.let { Text("Source: $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary) }
                when {
                    isLyricsLoading -> Text("Loading lyrics…")
                    lyrics.isEmpty() -> Text("No lyrics available for this track.")
                    !isLyricsSynced -> Column(
                        Modifier.fillMaxWidth().heightIn(max = 240.dp).verticalScroll(rememberScrollState())
                    ) {
                        lyrics.forEach { lyric ->
                            Text(lyric.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    else -> {
                        val line = lyrics.lastOrNull { it.timeMs <= positionMs }
                        Text(line?.text ?: lyrics.first().text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}


@Composable
private fun VisualizerCanvas(waveform: ByteArray) {
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(84.dp)) {
        val amplitudes = waveformAmplitudes(waveform)
        if (amplitudes.isEmpty()) return@Canvas
        val centerY = size.height / 2f
        val step = size.width / amplitudes.size
        amplitudes.forEachIndexed { index, amplitude ->
            val x = index * step
            drawLine(
                color = Color(0xFF9B82F3),
                start = androidx.compose.ui.geometry.Offset(x, centerY),
                end = androidx.compose.ui.geometry.Offset(x, centerY + amplitude * size.height * 0.45f),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}


private fun formatMs(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    return String.format("%02d:%02d", safe / 60_000, (safe / 1_000) % 60)
}
