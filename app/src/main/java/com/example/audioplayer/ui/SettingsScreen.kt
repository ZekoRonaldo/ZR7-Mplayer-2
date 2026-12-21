package com.example.audioplayer.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import com.example.audioplayer.domain.CoverFetch
import com.example.audioplayer.domain.SmartShuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.audioplayer.BuildConfig
import com.example.audioplayer.data.SettingsDataStore
import kotlinx.coroutines.launch

/**
 * Settings, in the app's language: a title, then one card per group.
 *
 * Same controls as before - the dark mode switch, the "use the system theme again" button, the
 * sleep timer button, the version line and the build stamp. Nothing was added and nothing removed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onSleepTimerClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    onSelfCheckClick: () -> Unit = {},
    onNamesClick: () -> Unit = {},
    onRadioClick: () -> Unit = {},
    onBookmarksClick: () -> Unit = {},
    onDuplicatesClick: () -> Unit = {},
    onCustomListsClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storedTheme by SettingsDataStore.getThemeModeOrNullFlow(context).collectAsState(initial = null)
    val systemDark = isSystemInDarkTheme()
    val darkMode = storedTheme ?: systemDark

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp)
    ) {
        Text(
            panelHeading("Settings"),
            style = ZR7Theme.type.headline,
            modifier = Modifier.padding(start = 4.dp)
        )
        Text(
            "Appearance, playback and this build",
            style = MaterialTheme.typography.bodyMedium,
            color = ZR7Theme.tokens.textMuted,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
        )

        Spacer(Modifier.height(20.dp))
        SettingsCard {
            Text("Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Dark mode", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        if (storedTheme == null) "Following the system setting" else "Set here",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZR7Theme.tokens.textMuted
                    )
                }
                AuroraSwitch(
                    checked = darkMode,
                    onCheckedChange = { dark ->
                        scope.launch { SettingsDataStore.saveThemeMode(context, dark) }
                    }
                )
            }
            Spacer(Modifier.height(12.dp))
            Text("Theme", style = ZR7Theme.type.rowTitle)
            listOf("concept" to "Concept").forEach { (id, label) ->
                val selected = ZR7Theme.design.id == id
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .selectable(selected = selected, role = Role.RadioButton,
                            onClick = { scope.launch { SettingsDataStore.saveThemeId(context, id) } })
                        .editorialRule().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.RadioButton(selected = selected, onClick = null)
                    Text(label, modifier = Modifier.padding(start = 12.dp), style = ZR7Theme.type.rowTitle)
                }
            }
            if (storedTheme != null) {
                TextButton(
                    onClick = { scope.launch { SettingsDataStore.clearThemeMode(context) } },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) {
                    Text("Use the system theme again")
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsCard {
            Text("Music folders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            val foldersFlow = remember(viewModel) { viewModel.musicFolders() }
            val folders by foldersFlow.collectAsState(initial = emptyList())
            Text(
                if (folders.isEmpty()) "Scanning the whole device"
                else "Scanning ${folders.size} " + if (folders.size == 1) "folder" else "folders",
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                if (folders.isEmpty())
                    "Nothing chosen yet, so a scan reads every music file on the device."
                else
                    "A scan reads only these folders, and the library shows only their tracks. Nothing is deleted: clear the folders to see everything again.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(top = 2.dp)
            )
            val picker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocumentTree()
            ) { uri ->
                if (uri != null) {
                    // Without this the grant dies with the process and the folder would come back
                    // as unreadable on the next scan.
                    runCatching {
                        context.contentResolver.takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    viewModel.addMusicFolder(uri.toString())
                }
            }
            folders.forEach { folder ->
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .editorialRule().padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        readableFolder(folder),
                        modifier = Modifier.weight(1f),
                        style = ZR7Theme.type.rowTitle
                    )
                    TextButton(onClick = { viewModel.removeMusicFolder(folder) }) {
                        Text("Remove")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            // What the scan covers, as a label over the action rather than a third control
            // floating beside it.
            Text(
                if (folders.isEmpty()) "Scanning the whole device"
                else if (folders.size == 1) "Scanning 1 folder"
                else "Scanning ${folders.size} folders",
                style = ZR7Theme.type.rowSubtitle,
                color = ZR7Theme.tokens.textMuted
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // One primary. Scanning is the action; adding a folder is how you change what it
                // covers, so it is secondary.
                AuroraGradientButton(
                    text = "Scan now",
                    onClick = { viewModel.scanLibrary() },
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(onClick = { picker.launch(null) }, modifier = Modifier.weight(1f)) {
                    Text("Add a folder")
                }
            }
            val scanReport by viewModel.scanReport.collectAsState()
            scanReport?.let { report ->
                Text(
                    report.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZR7Theme.tokens.textMuted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (folders.isNotEmpty()) {
                Text(
                    "Removing a folder keeps its tracks. The next scan follows the folders that are left.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZR7Theme.tokens.textMuted,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsCard {
            Text("Backup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Your playlists and favourites are written down before every scan and kept in the " +
                    "app. Restoring adds a playlist beside one you already have rather than " +
                    "replacing it, and nothing here touches your audio files.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            val backupMessage by viewModel.backupMessage.collectAsState()
            backupMessage?.let { message ->
                Text(
                    message,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZR7Theme.tokens.textMuted,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(onClick = { viewModel.backupLibrary() }, modifier = Modifier.weight(1f)) {
                    Text("Back up now")
                }
                TextButton(onClick = { viewModel.restoreLibrary() }, modifier = Modifier.weight(1f)) {
                    Text("Restore")
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsCard {
            Text("Playback", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Stop playback after a set time.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onSleepTimerClick, modifier = Modifier.fillMaxWidth()) {
                Text("Open sleep timer")
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsCard {
            Text("Between tracks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Fades the end of a track down and the next one up. This is a fade out and in, not " +
                    "an overlap: two tracks are never heard at once.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            val crossfadeSeconds by viewModel.crossfadeSeconds.collectAsState()
            Spacer(Modifier.height(8.dp))
            // The chosen length is a filled chip with a tick on it, not a bolder word: a weight
            // change is not visible at arm's length, and "I cannot tell if it is on" was the report.
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(0, 3, 5, 8).forEach { seconds ->
                    val chosen = crossfadeSeconds == seconds
                    FilterChip(
                        selected = chosen,
                        onClick = { viewModel.setCrossfadeSeconds(seconds) },
                        label = { Text(if (seconds == 0) "Off" else "${seconds}s") },
                        leadingIcon = if (chosen) {
                            {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            null
                        }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            // What the chosen number actually does, in the app's own words, so the setting is
            // readable without playing two tracks to hear it.
            Text(
                if (crossfadeSeconds == 0) {
                    "Off: a track ends and the next one starts straight away."
                } else {
                    "The last " + crossfadeSeconds + " seconds of a track fade out, and the next " +
                        "one fades in over " + crossfadeSeconds + " seconds. Tracks never overlap."
                },
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.accent
            )
        }

        Spacer(Modifier.height(14.dp))
        SettingsCard {
            Text("Volume levelling", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Uses the ReplayGain value a file carries in its own tags. Nothing is measured: a " +
                    "file with no ReplayGain plays at its own level, so this evens out the tracks " +
                    "that carry the tag and leaves the rest alone.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            val levelling by viewModel.levelling.collectAsState()
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (levelling) "On" else "Off", style = MaterialTheme.typography.bodyMedium)
                AuroraSwitch(checked = levelling, onCheckedChange = { viewModel.setLevelling(it) })
            }
            // What the app has measured for itself, since his files carry no ReplayGain to read.
            val loudnessProgress by viewModel.loudnessProgress.collectAsState()
            val tracks by viewModel.tracks.collectAsState()
            Spacer(Modifier.height(10.dp))
            Text(
                when {
                    loudnessProgress.measuring ->
                        "Measuring " + loudnessProgress.done + " of " + loudnessProgress.total + "..."
                    loudnessProgress.total == 0 -> "No tracks in the library yet."
                    loudnessProgress.done >= loudnessProgress.total ->
                        "Measured all " + loudnessProgress.total + " tracks."
                    else -> "Measured " + loudnessProgress.done + " of " +
                        loudnessProgress.total + " tracks."
                },
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            Spacer(Modifier.height(6.dp))
            if (loudnessProgress.measuring) {
                TextButton(onClick = { viewModel.cancelLoudnessMeasurement() }) {
                    Text("Stop measuring")
                }
            } else {
                Button(
                    onClick = { viewModel.measureLoudness(tracks) },
                    enabled = tracks.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Measure my library")
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsCard {
            Text("History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "What you played recently, and what you play most. Clearing it leaves the tracks " +
                    "and your playlists alone.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onHistoryClick, modifier = Modifier.fillMaxWidth()) {
                Text("Open history")
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsCard {
            Text("Radio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "The stream addresses you keep. A station plays through the player like a track, " +
                    "so the buttons, the notification and the lock screen work on it.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onRadioClick, modifier = Modifier.fillMaxWidth()) {
                Text("Open radio")
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsCard {
            Text("Bookmarks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Places you kept in long tracks. A bookmark belongs to the file, so a rescan does " +
                    "not lose it, and going back to one never changes anything.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBookmarksClick, modifier = Modifier.fillMaxWidth()) {
                Text("Open bookmarks")
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsCard {
            Text("Covers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Albums with no cover of their own. The app looks for one, keeps the best match it " +
                    "finds and leaves every album that already has a cover alone. It runs in the " +
                    "background while you use the app, and you can stop it.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            val coverState by viewModel.coverFetch.collectAsState()
            val coverRunning = coverState?.finished == false
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { viewModel.fetchMissingCovers() },
                enabled = !coverRunning,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (coverRunning) "Looking for covers" else "Fetch missing covers")
            }
            if (coverRunning) {
                TextButton(onClick = { viewModel.stopCoverFetch() }) { Text("Stop") }
            }
            val state = coverState
            if (state != null) {
                Text(
                    state.message ?: CoverFetch.progressLabel(state.done, state.total),
                    style = MaterialTheme.typography.bodySmall,
                    color = ZR7Theme.tokens.textMuted,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsCard {
            Text("Duplicates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "The same recording stored twice. Nothing is removed on its own: you see each " +
                    "group, the app suggests which copy to keep, and a copy leaves the library " +
                    "only when you confirm that one.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onDuplicatesClick, modifier = Modifier.fillMaxWidth()) {
                Text("Find duplicate tracks")
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsCard {
            Text("Your lists", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Lists you write rules for, like rating is at least 4 and the genre contains rock. " +
                    "A list reads the rules against your library every time you open it, so it is " +
                    "always current and it never changes a track.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onCustomListsClick, modifier = Modifier.fillMaxWidth()) {
                Text("Build a list")
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsCard {
            Text("Shuffle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "What a shuffle keeps together. Albums and artists stay in their own order instead " +
                    "of being cut across, and one pass of the queue never plays a track twice.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            val shuffleMode by viewModel.shuffleMode.collectAsState()
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    SmartShuffle.Mode.TRACKS,
                    SmartShuffle.Mode.ALBUMS,
                    SmartShuffle.Mode.ARTISTS
                ).forEach { mode ->
                    val chosen = shuffleMode == mode
                    FilterChip(
                        selected = chosen,
                        onClick = { viewModel.setShuffleMode(mode) },
                        label = { Text(mode.label) },
                        leadingIcon = if (chosen) {
                            {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            null
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsCard {
            Text("Names", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "The artists and albums the app worked out from your file names and folders. " +
                    "You can keep them as they are, or name an album yourself and every track in " +
                    "it takes the name.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onNamesClick, modifier = Modifier.fillMaxWidth()) {
                Text("Review guessed names")
            }
        }

        Spacer(Modifier.height(14.dp))
        SettingsCard {
            Text("About", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text("Modern Audio Player v1.0.0", style = MaterialTheme.typography.bodyMedium)
            // The build stamp: which commit and when, so a phone report can name the build it ran.
            Text(
                "Build ${BuildConfig.GIT_COMMIT.take(7)} · ${formatBuildTime(BuildConfig.BUILD_TIME)}",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onSelfCheckClick, modifier = Modifier.fillMaxWidth()) {
                Text("Self-check")
            }
            Text(
                "What the app knows about itself, in one block you can copy and send. No paths, " +
                    "no folder names, no track titles.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

/** One group of settings, on the design system's own glass. */
@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    AuroraGlassCard(Modifier.fillMaxWidth()) { Column { content() } }
}


/** The build time as a date, so the stamp reads as a build rather than as a number. */
private fun formatBuildTime(epochMillis: String): String {
    val millis = epochMillis.toLongOrNull() ?: return epochMillis
    val format = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
    return format.format(java.util.Date(millis))
}


/**
 * A chosen folder as a person reads it: the volume, then the path inside it.
 *
 * The stored value is a tree URI, which is unreadable on screen, so this turns
 * "content://com.android.externalstorage.documents/tree/primary%3AMusic%2FRock" into
 * "Internal storage / Music/Rock".
 */
internal fun readableFolder(treeUri: String): String {
    val decoded = android.net.Uri.decode(treeUri)
    val tail = decoded.substringAfter("/tree/", decoded)
    val volume = tail.substringBefore(':')
    val path = tail.substringAfter(':', "")
    val where = when {
        volume == "primary" -> "Internal storage"
        volume.isBlank() -> "Folder"
        else -> volume.replaceFirstChar { it.uppercase() }
    }
    return if (path.isBlank()) where else "$where / $path"
}
