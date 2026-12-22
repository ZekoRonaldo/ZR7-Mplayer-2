package com.example.audioplayer.ui


import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Card
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import com.example.audioplayer.audio.ExoPlayerWrapper
import com.example.audioplayer.audio.PlaybackController
import com.example.audioplayer.audio.VisualizerReader
import com.example.audioplayer.audio.WaveformTap
import com.example.audioplayer.data.TrackOverrideEntity
import com.example.audioplayer.domain.VisualizerStyle
import com.example.audioplayer.audio.waveformAmplitudes
import com.example.audioplayer.audio.visualizerStatusName
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.domain.Track
import com.example.audioplayer.lyrics.LyricsLine
import com.example.audioplayer.lyrics.LyricsRepository


@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun NowPlayingScreen(
    viewModel: MainViewModel,
    track: Track? = null,
    onOpenQueue: () -> Unit = {},
    onOpenAudioInfo: () -> Unit = {},
    onOpenLyrics: () -> Unit = {},
    onBack: () -> Unit = {}
) {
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
    val captureCallbacks by visualizer.callbacks.collectAsState()
    val tapWaveform by WaveformTap.waveform.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()
    val shuffleEnabled by viewModel.shuffleEnabled.collectAsState()
    val visualizerStyle by viewModel.visualizerStyle.collectAsState()
    var notSharingAudio by remember { mutableStateOf(false) }
    val artworkPreviews by viewModel.artworkPreviews.collectAsState()
    val findingArtwork by viewModel.findingArtwork.collectAsState()
    val artworkNotice by viewModel.artworkNotice.collectAsState()
    var showArtistEditor by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var showSpeedPicker by remember { mutableStateOf(false) }
    val playbackSpeed by viewModel.speed.collectAsState()
    var artistDraft by remember { mutableStateOf("") }


    val currentTrack = when (val state = playbackState) {
        is PlaybackState.Playing -> state.track
        is PlaybackState.Paused -> state.track
        is PlaybackState.Buffering -> state.track
        else -> track
    }

    // One motion in the app so far: the cover and the title fade into the next track instead of
    // snapping. Zero when the system has animations turned off, so the screen cuts instead.
    val changeMs = Motion.durationMs(Motion.TRACK_CHANGE_MS, rememberMotionEnabled())
    // Only what the cover and the title show, so marking a track a favourite does not set the
    // track-change fade running again.
    val showing = currentTrack?.let {
        NowShowing(it.id, it.albumArtUri, it.filePath, it.title, it.artist)
    }


    LaunchedEffect(currentTrack?.id) {
        player.resetWaveform()
        notSharingAudio = false
        if (currentTrack != null) lyricsRepository.loadLyricsForTrack(currentTrack)
        else lyricsRepository.clear()
    }


    // The visualiser belongs to the player, which the music service keeps alive, so this screen no
    // longer attaches or stops it: leaving the screen used to stop the bars while the music played
    // on. All that is left here is telling the player the permission just arrived.
    LaunchedEffect(hasVisualizerPermission) {
        if (hasVisualizerPermission) player.attachVisualizer()
    }


    // If neither the platform visualizer nor our own tap has produced a frame a couple of seconds
    // into playback, the device is not sharing its audio with us and the card says so rather than
    // staying blank.
    LaunchedEffect(currentTrack?.id, playbackState is PlaybackState.Playing) {
        if (playbackState !is PlaybackState.Playing) return@LaunchedEffect
        delay(2500)
        notSharingAudio = WaveformTap.frameCount() == 0 &&
            visualizer.frames.value == 0 &&
            visualizer.callbacks.value == 0
    }


    // The artwork fills the screen behind everything, blurred and darkened, so the screen keeps
    // one colour story whatever the track looks like.
    Box(Modifier.fillMaxSize()) {
        // The way back, where the board puts it: a chevron over the artwork at the top left.
        AuroraIconButton(
            icon = Zr7Icons.KeyboardArrowDown,
            contentDescription = "Collapse",
            onClick = onBack,
            // Above the artwork wash, which is drawn after this in the same box.
            modifier = Modifier.align(Alignment.TopStart).zIndex(1f).padding(start = 14.dp, top = 14.dp),
            size = 40.dp,
            fill = Color(0x40FFFFFF)
        )
        // His top bar carries the track's own actions on the right, so the face of the screen
        // stays the picture, the title and the controls.
        var showActions by remember { mutableStateOf(false) }
        // The lyrics and the visualiser are real parts of the app, but the board keeps them off
        // the face of the screen: the picture, the title and the transport are what plays.
        var showExtras by remember { mutableStateOf(false) }
        Box(Modifier.align(Alignment.TopEnd).zIndex(1f).padding(end = 10.dp, top = 14.dp)) {
            AuroraIconButton(
                icon = Zr7Icons.MoreVert,
                contentDescription = "Track actions",
                onClick = { showActions = true },
                size = 40.dp,
                fill = Color(0x40FFFFFF)
            )
            DropdownMenu(expanded = showActions, onDismissRequest = { showActions = false }) {
                val track = currentTrack
                if (track != null) {
                    DropdownMenuItem(
                        text = { Text(if (findingArtwork) "Looking for a cover" else "Find cover") },
                        onClick = { showActions = false; viewModel.findArtwork(track) }
                    )
                    if (track.appCoverPath != null) {
                        DropdownMenuItem(
                            text = { Text("Drop cover") },
                            onClick = { showActions = false; viewModel.clearArtwork(track) }
                        )
                    } else if (track.albumArtUri != null) {
                        DropdownMenuItem(
                            text = { Text("Cover is inside the file") },
                            onClick = { showActions = false }
                        )
                    }
                }
                DropdownMenuItem(
                    text = { Text("Queue") },
                    onClick = { showActions = false; onOpenQueue() }
                )
                DropdownMenuItem(
                    text = { Text("Audio info") },
                    onClick = { showActions = false; onOpenAudioInfo() }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            "Speed " + com.example.audioplayer.domain.PlaybackSpeed.label(playbackSpeed)
                        )
                    },
                    onClick = { showActions = false; showSpeedPicker = true }
                )
                DropdownMenuItem(
                    text = { Text(if (showExtras) "Hide lyrics and visualiser" else "Lyrics and visualiser") },
                    onClick = { showActions = false; showExtras = !showExtras }
                )
            }
        }
        val flatDesign = ZR7Theme.design.containerStyle != ContainerStyle.CARD
        // The cover is the screen, the way the board has it: edge to edge, no frame, no card.
        // Only the lower half darkens, so the title and the controls sit on the picture and stay
        // readable whatever the artwork looks like.
        // With album art off the screen keeps its layout and its scrim, and sits on the page
        // colour instead of on a picture.
        val showAlbumArt by viewModel.showAlbumArt.collectAsState()
        if (showAlbumArt) {
            ArtworkBackdrop(currentTrack?.albumArtUri)
        } else {
            Box(Modifier.fillMaxSize().background(ZR7Theme.tokens.page))
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0.00f to Color(0x00000000),
                    0.30f to Color(0x33080614),
                    0.58f to Color(0x990A0718),
                    1.00f to Color(0xF20A0718)
                )
            )
        )
        // The mockup closes the screen with a glowing wave under the transport.
        Zr7Wave(
            modifier = Modifier.fillMaxWidth().height(160.dp).align(Alignment.BottomCenter),
            first = Color(0xFF6E8CFF),
            second = Color(0xFFB388FF),
            lines = 7
        )

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // No header label: the board leads with the artwork, so the cover is the top of the
            // screen and the title sits under it.
            Spacer(Modifier.height(6.dp))


            // A Crossfade rather than a queued animation: skipping three tracks in a row starts
            // the next fade from wherever the last one had got to, so nothing piles up behind it.
            // No inset cover any more: the artwork is the screen behind this column, so the
            // column starts where the picture's lower half begins.
            Spacer(Modifier.height(470.dp))


            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(20.dp))
                Crossfade(
                    targetState = showing,
                    animationSpec = tween(changeMs),
                    label = "title-change"
                ) { shown ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = panelHeading(shown?.title ?: "No track selected"),
                            // The mockup's title: 24sp semibold white, two lines at most.
                            style = MaterialTheme.typography.headlineSmall,
                            fontSize = 24.sp,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = shown?.artist ?: "Choose music from your library",
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 15.sp,
                            color = Color(0xCCFFFFFF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                // A guessed artist says so, and can be kept or replaced in one tap. Nothing the app
                // worked out is ever shown as if the file had said it.
                if (currentTrack != null &&
                    currentTrack.artistSource == TrackOverrideEntity.SOURCE_INFERRED
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Suggested from the file name",
                            style = MaterialTheme.typography.labelSmall,
                            color = ZR7Theme.tokens.textMuted
                        )
                        TextButton(onClick = { viewModel.keepSuggestedArtist(currentTrack) }) {
                            Text("Keep", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = { artistDraft = currentTrack.artist; showArtistEditor = true }) {
                            Text("Change", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                // A cover found online is a suggestion like any other: he sees it, chooses it or
                // turns it down, and the whole album takes the one he picks.
                if (currentTrack != null) {
                    // The cover actions live in the top bar menu now, not across the picture.
                    // What the last cover action did, or why it could not do it.
                    val notice = artworkNotice
                    if (notice != null && notice.trackId == currentTrack.id) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)
                        ) {
                            Text(
                                notice.text,
                                style = MaterialTheme.typography.labelSmall,
                                color = ZR7Theme.tokens.textMuted,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.dismissArtworkNotice() }) {
                                Text("Close", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (artworkPreviews.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)
                        ) {
                            artworkPreviews.forEach { preview ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CoverArt(
                                        model = preview.path,
                                        contentDescription = "Cover suggestion",
                                        modifier = Modifier.size(76.dp).clip(RoundedCornerShape(10.dp))
                                    )
                                    TextButton(onClick = { viewModel.chooseArtwork(preview) }) {
                                        Text("Use", style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(onClick = { viewModel.rejectArtwork(preview) }) {
                                        Text("No", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }


                Spacer(Modifier.height(12.dp))
                // The handle appears only while a finger is on the bar; at rest the bar alone shows
                // the position.
                ScrubBar(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = { viewModel.seekTo(it) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatMs(positionMs), style = MaterialTheme.typography.labelSmall)
                    Text(formatMs(durationMs), style = MaterialTheme.typography.labelSmall)
                }


                Spacer(Modifier.height(4.dp))
                // The transport is the component set's own row, so the controls here are the same
                // shapes and the same ink as everywhere else in the app.
                AuroraPlaybackControls(
                    isPlaying = playbackState is PlaybackState.Playing,
                    onPlayPause = { viewModel.togglePlayback() },
                    onNext = { viewModel.seekToNext() },
                    onPrevious = { viewModel.seekToPrevious() },
                    onShuffle = { viewModel.toggleShuffle() },
                    onRepeat = { viewModel.cycleRepeatMode() },
                    shuffleOn = shuffleEnabled,
                    repeatOn = repeatMode != PlaybackController.REPEAT_OFF,
                    repeatOne = repeatMode == PlaybackController.REPEAT_ONE,
                    // The board's transport: a white disc on the picture, white marks beside it.
                    onDark = true,
                    modifier = Modifier.fillMaxWidth()
                )


                if (showExtras) {
                LyricsSection(
                    lyrics = lyrics,
                    positionMs = positionMs,
                    isLoading = isLyricsLoading,
                    source = lyricsSource,
                    isSynced = isLyricsSynced,
                    onOpenFull = onOpenLyrics
                )


                DesignGroup(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    // On the dark screen the card is a film of light over the wash, not a pale
                    // panel: the ink inside it is light.
                    containerColor = if (ZR7Theme.design.palette.textPrimary.luminance() > 0.5f) {
                        Color(0x33FFFFFF)
                    } else {
                        ZR7Theme.tokens.card.copy(alpha = 0.72f)
                    }
                ) {
                    Text(
                        "Visualizer",
                        style = ZR7Theme.type.rowTitle,
                        modifier = Modifier.clickable { showDiagnostics = !showDiagnostics }
                    )
                    // Our own tap first: it sees every sample the player renders, so it works even
                    // where the platform visualizer is starved by the output path.
                    val drawn = if (tapWaveform.isNotEmpty()) tapWaveform else waveform
                    when {
                        drawn.isNotEmpty() -> VisualizerCanvas(drawn, visualizerStyle)
                        notSharingAudio -> Text(
                            "This device is not sharing its audio with the app, so there is nothing " +
                                "to draw. Playback is not affected.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZR7Theme.tokens.textMuted,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        else -> Text(
                            "Nothing to draw yet: the visualiser needs a track playing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ZR7Theme.tokens.textMuted,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    if (drawn.isNotEmpty()) {
                        // The same audio, drawn four ways. The choice is remembered, so the card
                        // opens in the style that was last picked.
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VisualizerStyle.values().forEach { style ->
                                val selected = visualizerStyle == style
                                TextButton(
                                    onClick = { viewModel.setVisualizerStyle(style) },
                                    colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                                        contentColor = if (selected) ZR7Theme.tokens.accent
                                        else ZR7Theme.tokens.textMuted
                                    )
                                ) {
                                    Text(
                                        style.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }


                }
                if (showSpeedPicker) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showSpeedPicker = false },
                        title = { Text("Speed") },
                        text = {
                            Column {
                                com.example.audioplayer.domain.PlaybackSpeed.CHOICES.forEach { choice ->
                                    Text(
                                        com.example.audioplayer.domain.PlaybackSpeed.label(choice) +
                                            if (choice == 1.0f) " (normal)" else "",
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.fillMaxWidth()
                                            .clickable {
                                                viewModel.setSpeed(choice)
                                                showSpeedPicker = false
                                            }
                                            .padding(vertical = 10.dp)
                                    )
                                }
                                Text(
                                    "The speed lasts until the app is closed, so it always opens at " +
                                        "normal speed. The pitch stays natural.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ZR7Theme.tokens.textMuted,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showSpeedPicker = false }) { Text("Close") }
                        }
                    )
                }


                if (showArtistEditor && currentTrack != null) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showArtistEditor = false },
                        title = { Text("Artist") },
                        text = {
                            androidx.compose.material3.OutlinedTextField(
                                value = artistDraft,
                                onValueChange = { artistDraft = it },
                                singleLine = true,
                                label = { Text("Artist name") }
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                viewModel.correctArtist(currentTrack, artistDraft)
                                showArtistEditor = false
                            }) { Text("Save") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showArtistEditor = false }) { Text("Cancel") }
                        }
                    )
                }


                // The readout is a diagnostic, not part of the screen: it shows when the visualiser
                // card's title is tapped, and stays out of the way otherwise.
                if (showDiagnostics) Text(
                    text = "$diagnostics mic=${if (hasVisualizerPermission) "granted" else "no"} " +
                        "sess=$audioSessionId vis=${visualizer.attachedSessionId} " +
                        "rate=${visualizer.captureRate} en=${visualizerStatusName(visualizer.enableStatus)} " +
                        "cb=$captureCallbacks frames=$captureFrames",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZR7Theme.tokens.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
                )
            }
        }
    }
}


/** The track's own artwork, blown up and softened, sitting behind the whole screen. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ArtworkBackdrop(uri: String?) {
    if (uri == null) {
        // No artwork is a state, not a hole: the accent colour carries the screen instead.
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(
                        ZR7Theme.tokens.accent.copy(alpha = 0.35f),
                        ZR7Theme.tokens.washEndColor.copy(alpha = 0.18f),
                        ZR7Theme.tokens.elevated
                    )
                )
            )
        )
        return
    }
    // The cover sits behind the wash at low strength, so the screen keeps one colour whatever the
    // artwork is. No blur: it is the wash that carries the screen, and a blurred layer that does
    // not render leaves a hard-edged wedge across the middle of it.
    CoverArt(
        model = uri,
        contentDescription = null,
        // Stronger than before: the board lets the artwork's own colour into the page rather than
        // laying one violet over everything.
        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.34f }
    )
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                // The board's own light, at strength: violet into indigo, deepest where the
                // transport sits, so the ink on it is light all the way down.
                0.00f to Color(0xCC6D28D9),
                0.32f to Color(0xE04C1D95),
                0.62f to Color(0xF2312E81),
                0.84f to Color(0xFA3B1E63),
                1.00f to Color(0xFC120B24)
            )
        )
    )
    // A warm light low on the left, so the dark screen carries two temperatures the way the
    // board's does rather than one violet.
    Box(
        Modifier.fillMaxSize().background(
            // A concrete centre, because an infinite one draws nothing: the warm light sits low on
            // the left, where the board's pink falls.
            Brush.radialGradient(
                colors = listOf(Color(0x4DE88FB9), Color(0x00E88FB9)),
                center = Offset(60f, 1500f),
                radius = 900f
            )
        )
    )
}


/**
 * The artwork, sized from the screen rather than a fixed box: a square that keeps a margin on the
 * narrowest phones, rounded on all four corners and lifted off the blurred backdrop by a shadow.
 */
@Composable
private fun ArtworkPanel(uri: String?, seed: String) {
    val flatDesign = ZR7Theme.design.containerStyle != ContainerStyle.CARD
    val artworkShape = RoundedCornerShape(editorialRadius(24.dp, artwork = true))
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).aspectRatio(1f)
            .then(if (flatDesign) Modifier else Modifier.shadow(30.dp, artworkShape, clip = false))
            .clip(artworkShape)
            // The light catches the top edge of the sleeve, the way it does on the board.
            .border(
                1.dp,
                Brush.verticalGradient(listOf(Color(0x80FFFFFF), Color(0x1AFFFFFF))),
                artworkShape
            )
            .instrumentFrame(),
        contentAlignment = Alignment.Center
    ) {
        if (uri != null) {
            CoverArt(
                model = uri,
                contentDescription = "Album artwork",
                modifier = Modifier.fillMaxSize(),
                fallback = { FullArtworkPlaceholder(seed) }
            )
        } else {
            FullArtworkPlaceholder(seed)
        }
    }
}

@Composable
private fun FullArtworkPlaceholder(seed: String) {
    ArtworkPlaceholder(seed, Modifier.fillMaxSize()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Zr7Icon(Zr7Icons.Album, contentDescription = "Album artwork", modifier = Modifier.size(96.dp),
                tint = ZR7Theme.tokens.textMuted.copy(alpha = 0.85f))
            Spacer(Modifier.height(10.dp))
            Text("No artwork", style = MaterialTheme.typography.labelMedium, color = ZR7Theme.tokens.textMuted)
        }
    }
}


/**
 * The lyric area under the transport.
 *
 * Synced lyrics show a three-line window with the line being sung held large in the middle, so the
 * next line is visible before it arrives. Plain lyrics keep their scrollable full text, and the
 * loading and no-lyrics states are unchanged.
 */
@Composable
private fun LyricsSection(
    lyrics: List<LyricsLine>,
    positionMs: Long,
    isLoading: Boolean,
    source: String?,
    isSynced: Boolean,
    onOpenFull: () -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Lyrics", style = MaterialTheme.typography.labelLarge)
            if (source != null) {
                Text(
                    " · $source",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZR7Theme.tokens.washEndColor
                )
            }
            // The full screen reads the same repository, so this only opens it; it never fetches
            // anything the panel has not already fetched.
            TextButton(onClick = onOpenFull) {
                Text("Full screen", style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(6.dp))
        when {
            isLoading -> Text("Loading lyrics…", style = MaterialTheme.typography.bodyMedium)
            lyrics.isEmpty() -> Text(
                "No lyrics found for this track, locally or online.",
                style = MaterialTheme.typography.bodyMedium,
                color = ZR7Theme.tokens.textMuted
            )
            !isSynced -> Column(
                Modifier.fillMaxWidth().heightIn(max = 240.dp).verticalScroll(rememberScrollState())
            ) {
                lyrics.forEach { lyric ->
                    Text(lyric.text, style = MaterialTheme.typography.bodyMedium)
                }
            }
            else -> LyricsWindow(lyrics = lyrics, positionMs = positionMs)
        }
    }
}


/** Previous, current and next lyric line; the current one is the large line in the middle. */
@Composable
private fun LyricsWindow(lyrics: List<LyricsLine>, positionMs: Long) {
    val index = lyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    val previous = lyrics.getOrNull(index - 1)
    val current = lyrics.getOrNull(index)
    val next = lyrics.getOrNull(index + 1)
    Column(
        modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = previous?.text.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = ZR7Theme.tokens.textMuted.copy(alpha = 0.55f),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = current?.text.orEmpty(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = ZR7Theme.tokens.accent,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
        )
        Text(
            text = next?.text.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = ZR7Theme.tokens.textMuted.copy(alpha = 0.55f),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}


@Composable
private fun VisualizerCanvas(waveform: ByteArray, style: VisualizerStyle) {
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(96.dp)) {
        val amplitudes = waveformAmplitudes(waveform)
        if (amplitudes.isEmpty()) return@Canvas
        val accent = Color(0xFFB7A0FF)
        val centreY = size.height / 2f
        when (style) {
            VisualizerStyle.BARS -> {
                // Discrete bars hanging from the centre line.
                val step = size.width / amplitudes.size
                amplitudes.forEachIndexed { index, amplitude ->
                    val x = index * step
                    drawLine(
                        color = accent,
                        start = androidx.compose.ui.geometry.Offset(x, centreY),
                        end = androidx.compose.ui.geometry.Offset(
                            x,
                            centreY + amplitude * size.height * 0.45f
                        ),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }

            VisualizerStyle.MIRROR -> {
                // The same bars reflected above the line, so the card reads as one waveform.
                val step = size.width / amplitudes.size
                amplitudes.forEachIndexed { index, amplitude ->
                    val x = index * step
                    val half = amplitude * size.height * 0.42f
                    drawLine(
                        color = accent,
                        start = androidx.compose.ui.geometry.Offset(x, centreY - half),
                        end = androidx.compose.ui.geometry.Offset(x, centreY + half),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }

            VisualizerStyle.ENVELOPE -> {
                // A smooth filled shape instead of bars: the points are joined with curves and the
                // whole thing is mirrored around the centre line.
                val step = size.width / (amplitudes.size - 1).coerceAtLeast(1)
                val height = size.height * 0.40f
                val envelope = androidx.compose.ui.graphics.Path()
                val firstY = centreY - amplitudes.first() * height
                envelope.moveTo(0f, firstY)
                var previousX = 0f
                var previousY = firstY
                amplitudes.forEachIndexed { index, amplitude ->
                    if (index == 0) return@forEachIndexed
                    val x = index * step
                    val y = centreY - amplitude * height
                    val midX = (previousX + x) / 2f
                    envelope.quadraticBezierTo(previousX, previousY, midX, (previousY + y) / 2f)
                    previousX = x
                    previousY = y
                }
                envelope.lineTo(size.width, previousY)
                envelope.lineTo(size.width, centreY + (centreY - previousY))
                for (index in amplitudes.indices.reversed()) {
                    envelope.lineTo(index * step, centreY + amplitudes[index] * height)
                }
                envelope.close()
                drawPath(envelope, accent.copy(alpha = 0.30f))
                drawPath(
                    path = envelope,
                    color = accent,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                )
            }

            VisualizerStyle.RADIAL -> {
                // Spokes around a small circle, their length following the audio.
                val centre = androidx.compose.ui.geometry.Offset(size.width / 2f, centreY)
                val innerRadius = size.minDimension * 0.16f
                val spokeCount = amplitudes.size
                amplitudes.forEachIndexed { index, amplitude ->
                    val angle = (index.toFloat() / spokeCount) * (2f * Math.PI.toFloat())
                    val cos = kotlin.math.cos(angle)
                    val sin = kotlin.math.sin(angle)
                    val outerRadius = innerRadius + amplitude * size.minDimension * 0.22f
                    drawLine(
                        color = accent,
                        start = androidx.compose.ui.geometry.Offset(
                            centre.x + cos * innerRadius,
                            centre.y + sin * innerRadius
                        ),
                        end = androidx.compose.ui.geometry.Offset(
                            centre.x + cos * outerRadius,
                            centre.y + sin * outerRadius
                        ),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
        }
    }
}


/**
 * What the cover and the title are showing, so the track-change fade runs when the track changes
 * and not when anything else about it does.
 */
private data class NowShowing(
    val id: Long,
    val artUri: String?,
    val path: String,
    val title: String,
    val artist: String
)


private fun formatMs(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    return String.format("%02d:%02d", safe / 60_000, (safe / 1_000) % 60)
}


/**
 * The scrub bar, drawn by hand.
 *
 * Material's slider always paints a thumb and a halo, and a transparent thumb colour still leaves a
 * shape on some versions - that is the dot he saw at rest. This draws a line, and adds a dot only
 * while a finger is on it, so at rest the bar is the only thing visible.
 */
@Composable
private fun ScrubBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val total = durationMs.coerceAtLeast(1L).toFloat()
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableStateOf(0f) }
    val shown = if (dragging) dragValue else positionMs.coerceIn(0L, total.toLong()).toFloat()
    // The mockup's seek fill runs violet into pink rather than sitting on one accent.
    val accent = Zr7Tokens.seekAccent
    val accentEnd = Color(0xFFF073C0)
    val rail = Color(0x66FFFFFF)

    Canvas(
        modifier
            .height(30.dp)
            .pointerInput(total) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        dragValue = (offset.x / size.width.toFloat() * total).coerceIn(0f, total)
                    },
                    onDragEnd = {
                        dragging = false
                        onSeek(dragValue.toLong())
                    },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { change, delta ->
                        change.consume()
                        dragValue = (dragValue + delta / size.width.toFloat() * total).coerceIn(0f, total)
                    }
                )
            }
            .pointerInput(total) {
                detectTapGestures { offset ->
                    onSeek((offset.x / size.width.toFloat() * total).toLong())
                }
            }
    ) {
        val y = size.height / 2f
        val fraction = (shown / total).coerceIn(0f, 1f)
        val stroke = 3.dp.toPx()
        drawLine(rail, Offset(0f, y), Offset(size.width, y), strokeWidth = stroke, cap = StrokeCap.Round)
        if (fraction > 0f) {
            drawLine(accent, Offset(0f, y), Offset(size.width * fraction, y), strokeWidth = stroke, cap = StrokeCap.Round)
        }
        if (dragging) {
            drawCircle(accent, radius = 8.dp.toPx(), center = Offset(size.width * fraction, y))
        }
    }
}
