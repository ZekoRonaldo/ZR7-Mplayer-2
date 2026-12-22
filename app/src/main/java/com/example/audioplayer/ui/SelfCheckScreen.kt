package com.example.audioplayer.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.audioplayer.BuildConfig
import com.example.audioplayer.audio.AudioEffectController
import com.example.audioplayer.data.AudioPermission
import com.example.audioplayer.domain.AppFacts
import com.example.audioplayer.domain.AppReport
import com.example.audioplayer.domain.PlaybackState

/**
 * The self-check: what the app believes is true right now, in one block he can copy and send.
 *
 * Written for the case where something is wrong on his phone and the report would otherwise be a
 * sentence. It states only what the app already knows, says "unknown" where it does not know, and
 * carries nothing personal - no paths, no folder names, no track titles.
 */
@Composable
fun SelfCheckScreen(viewModel: MainViewModel, onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val tracks by viewModel.tracks.collectAsState()
    val shown by viewModel.visibleTracks.collectAsState()
    val missing by viewModel.missingTracks.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val diagnostics by viewModel.diagnostics.collectAsState()
    val scanReport by viewModel.scanReport.collectAsState()
    val folderFlow = remember { viewModel.musicFolders() }
    val folders by folderFlow.collectAsState(initial = emptyList())
    val effects = remember(context) { AudioEffectController.getInstance(context) }
    val route by effects.route.collectAsState()
    val equaliserSupported by effects.supported.collectAsState()
    val equaliserEnabled by effects.enabled.collectAsState()

    val facts = AppFacts(
        versionName = BuildConfig.VERSION_NAME,
        commit = BuildConfig.GIT_COMMIT,
        buildTime = buildStamp(BuildConfig.BUILD_TIME),
        permissionGranted = AudioPermission.granted(context),
        foldersChosen = folders.size,
        libraryTracks = tracks.size,
        shownTracks = shown.size,
        missingTracks = missing.size,
        playlists = playlists.size,
        favourites = tracks.count { it.isFavorite },
        playbackState = playbackLabel(playbackState),
        outputRoute = route.label,
        equaliserSupported = equaliserSupported,
        equaliserEnabled = equaliserEnabled,
        scanMessage = scanReport?.message.orEmpty(),
        diagnostics = diagnostics
    )
    val report = remember(facts) { AppReport.text(facts) }

    Surface(Modifier.fillMaxSize(), color = Color.Transparent) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp)
        ) {
            Text(
                panelHeading("Self-check"),
                style = ZR7Theme.type.headline,
                color = ZR7Theme.tokens.textPrimary,
                modifier = Modifier.padding(start = 4.dp)
            )
            Text(
                "What the app knows about itself. Copy it and send it when something goes wrong.",
                style = MaterialTheme.typography.bodyMedium,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            )

            Spacer(Modifier.height(16.dp))
            DesignGroup(Modifier.fillMaxWidth(), containerColor = ZR7Theme.tokens.card) {
                Text(
                    report,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = ZR7Theme.tokens.textPrimary
                )
                Spacer(Modifier.height(12.dp))
                AuroraGradientButton(
                    text = "Copy the report",
                    onClick = { clipboard.setText(AnnotatedString(report)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "No file paths, no folder names, no track titles, nothing about your accounts.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZR7Theme.tokens.textMuted,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back") }
        }
    }
}

/** The build time as a date, so a report names the build rather than a number. */
private fun buildStamp(raw: String): String = runCatching {
    android.text.format.DateFormat.format("d MMM yyyy HH:mm", raw.toLong()).toString()
}.getOrDefault(raw)

/** The playback state in one word, which is all a report needs. */
private fun playbackLabel(state: PlaybackState): String = when (state) {
    is PlaybackState.Playing -> "playing"
    is PlaybackState.Paused -> "paused"
    is PlaybackState.Buffering -> "buffering"
    else -> "idle"
}
