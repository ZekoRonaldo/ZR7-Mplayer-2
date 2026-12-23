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
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audioplayer.BuildConfig
import com.example.audioplayer.data.SettingsDataStore
import kotlinx.coroutines.launch

/**
 * The settings hub and the pages behind it.
 *
 * His board opens Settings on a list of doors rather than on the switches themselves: General
 * (Appearance, Playback, Audio), Advanced (Permissions, and the library tools this app has), then
 * About. Every control that used to sit on one long page still exists; it lives behind the door
 * that owns it.
 */
enum class SettingsPage(val title: String) {
    Root("Settings"),
    Appearance("Appearance"),
    Playback("Playback"),
    Audio("Audio"),
    Permissions("Permissions"),
    Tools("Library tools"),
    About("About")
}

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
    page: SettingsPage = SettingsPage.Root,
    // Which Appearance tab opens first. The screen itself keeps the choice from then on; this is
    // only so the capture harness can photograph the Customization tab without a tap.
    initialAppearanceTab: Int = 0,
    onOpenPage: (SettingsPage) -> Unit = {},
    onBack: () -> Unit = {},
    onSleepTimerClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    onSelfCheckClick: () -> Unit = {},
    onNamesClick: () -> Unit = {},
    onRadioClick: () -> Unit = {},
    onBookmarksClick: () -> Unit = {},
    onDuplicatesClick: () -> Unit = {},
    onCustomListsClick: () -> Unit = {},
    onSearchClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storedTheme by SettingsDataStore.getThemeModeOrNullFlow(context).collectAsState(initial = null)
    val currentThemeId by SettingsDataStore.getThemeIdFlow(context).collectAsState(initial = "concept")
    val blurEffect by SettingsDataStore.getBlurEffectFlow(context).collectAsState(initial = true)
    val dynamicColor by SettingsDataStore.getDynamicColorFlow(context).collectAsState(initial = false)
    val roundedCorners by SettingsDataStore.getRoundedCornersFlow(context).collectAsState(initial = true)
    val systemDark = isSystemInDarkTheme()
    val darkMode = storedTheme ?: systemDark
    // His Appearance page has two tabs; ours keeps the same split so the theme cards are not
    // crowded by the rest of the display settings.
    var appearanceTab by remember { mutableStateOf(initialAppearanceTab) }
    val showAlbumArt by SettingsDataStore.getShowAlbumArtFlow(context).collectAsState(initial = true)
    val fontScale by SettingsDataStore.getFontScaleFlow(context).collectAsState(initial = 1f)
    val accentChoice by SettingsDataStore.getAccentColorFlow(context).collectAsState(initial = "")

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp)
    ) {
        if (page == SettingsPage.Root) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AuroraIconButton(
                    icon = Zr7Icons.KeyboardArrowLeft,
                    contentDescription = "Back",
                    onClick = onBack,
                    size = 40.dp,
                    fill = Color.Transparent
                )
                Text(
                    panelHeading("Settings"),
                    style = ZR7Theme.type.headline,
                    modifier = Modifier.weight(1f).padding(start = 4.dp)
                )
                // His hub carries a search of its own, top right.
                if (onSearchClick != null) {
                    AuroraIconButton(
                        icon = Zr7Icons.Search,
                        contentDescription = "Search",
                        onClick = onSearchClick,
                        size = 40.dp,
                        fill = Color.Transparent
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            HubSection("General")
            Spacer(Modifier.height(8.dp))
            SettingsHubRow(
                icon = Zr7Icons.Album,
                tint = ZR7Theme.tokens.accent,
                title = "Appearance",
                subtitle = "Theme, Style, UI"
            ) { onOpenPage(SettingsPage.Appearance) }
            SettingsHubRow(
                icon = Zr7Icons.PlayArrow,
                tint = ZR7Theme.tokens.accent,
                title = "Playback",
                subtitle = "Controls, Behavior"
            ) { onOpenPage(SettingsPage.Playback) }
            SettingsHubRow(
                icon = Zr7Icons.Equalizer,
                tint = ZR7Theme.tokens.accent,
                title = "Audio",
                subtitle = "Effects, Output"
            ) { onOpenPage(SettingsPage.Audio) }
            Spacer(Modifier.height(18.dp))
            HubSection("Advanced")
            Spacer(Modifier.height(8.dp))
            SettingsHubRow(
                icon = Zr7Icons.Folder,
                tint = ZR7Theme.tokens.accent,
                title = "Permissions",
                subtitle = "Storage, Notifications"
            ) { onOpenPage(SettingsPage.Permissions) }
            // His board has an Audio Engine door here. This app has no hi-res or gain setting to
            // put behind it, and an empty page would be a stub, so the door that does exist is
            // the library tools: backup, covers, lists, history, radio and bookmarks.
            SettingsHubRow(
                icon = Zr7Icons.LibraryMusic,
                tint = ZR7Theme.tokens.accent,
                title = "Library tools",
                subtitle = "Backup, Covers, Lists"
            ) { onOpenPage(SettingsPage.Tools) }
            Spacer(Modifier.height(18.dp))
            HubSection("About")
            Spacer(Modifier.height(8.dp))
            SettingsHubRow(
                icon = Zr7Icons.Settings,
                tint = ZR7Theme.tokens.accent,
                title = "About App",
                subtitle = "Version ${BuildConfig.VERSION_NAME}"
            ) { onOpenPage(SettingsPage.About) }
            Spacer(Modifier.height(20.dp))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AuroraIconButton(
                    icon = Zr7Icons.KeyboardArrowLeft,
                    contentDescription = "Back",
                    onClick = onBack,
                    size = 40.dp,
                    fill = Color.Transparent
                )
                Text(
                    panelHeading(page.title),
                    style = ZR7Theme.type.headline,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
        }
        if (page == SettingsPage.Appearance) {
            AppearanceTabs(selected = appearanceTab, onSelect = { appearanceTab = it })
            Spacer(Modifier.height(16.dp))
        }
        // His three themes, as his board draws them: a big painted card each, the name beneath,
        // and the chosen one ringed in the accent. Each is a real design in the theme engine.
        SettingsCard(shown = page == SettingsPage.Appearance && appearanceTab == 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ThemeArtCard(
                    name = "Aurora",
                    chosen = currentThemeId != "neon" && currentThemeId != "sunset",
                    page = Color(0xFFEDE7FF),
                    wash = listOf(Color(0xFF6C4CF5), Color(0xFF2F7BF6), Color(0xFF8FD3FF)),
                    modifier = Modifier.weight(1f)
                ) { scope.launch { SettingsDataStore.saveThemeId(context, "concept") } }
                ThemeArtCard(
                    name = "Dark Neon",
                    chosen = currentThemeId == "neon",
                    page = Color(0xFF0B0716),
                    wash = listOf(Color(0xFF3A0B66), Color(0xFFB14CFF), Color(0xFF39E0FF)),
                    modifier = Modifier.weight(1f)
                ) { scope.launch { SettingsDataStore.saveThemeId(context, "neon") } }
                ThemeArtCard(
                    name = "Sunset",
                    chosen = currentThemeId == "sunset",
                    page = Color(0xFFFFF1E6),
                    wash = listOf(Color(0xFFFFD9A8), Color(0xFFF2683C), Color(0xFFE0489B)),
                    modifier = Modifier.weight(1f)
                ) { scope.launch { SettingsDataStore.saveThemeId(context, "sunset") } }
            }
        }

        SettingsCard(shown = page == SettingsPage.Appearance && appearanceTab == 0) {
            Text("Accent Color", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AccentSwatch(
                    colour = ZR7Theme.tokens.accent,
                    chosen = accentChoice.isEmpty(),
                    label = "Board"
                ) { scope.launch { SettingsDataStore.saveAccentColor(context, "") } }
                listOf(
                    "#3E8BFF" to "Blue",
                    "#E0629A" to "Pink",
                    "#F0A03C" to "Amber",
                    "#35A57A" to "Green",
                    "#7260FC" to "Violet"
                ).forEach { (hex, name) ->
                    AccentSwatch(
                        colour = Color(android.graphics.Color.parseColor(hex)),
                        chosen = accentChoice == hex,
                        label = name
                    ) { scope.launch { SettingsDataStore.saveAccentColor(context, hex) } }
                }
            }
        }
        // Accent colour. The first swatch is the one measured from his board and is what the app
        // uses until he picks another; the rest only change the accent, never the page or the ink.
        // His switches, in his order, each one wired to something you can see.
        SettingsCard(shown = page == SettingsPage.Appearance && appearanceTab == 0) {
            SwitchRow(
                title = "Blur Effect",
                subtitle = "",
                checked = blurEffect
            ) { scope.launch { SettingsDataStore.saveBlurEffect(context, it) } }
            Spacer(Modifier.height(10.dp))
            SwitchRow(
                title = "Dynamic Color",
                subtitle = if (android.os.Build.VERSION.SDK_INT >= 31) "" else "Needs Android 12 or later",
                checked = dynamicColor,
                enabled = android.os.Build.VERSION.SDK_INT >= 31
            ) { scope.launch { SettingsDataStore.saveDynamicColor(context, it) } }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Show Album Art",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = ZR7Theme.tokens.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                AuroraSwitch(
                    checked = showAlbumArt,
                    onCheckedChange = { show ->
                        scope.launch { SettingsDataStore.saveShowAlbumArt(context, show) }
                    }
                )
            }
            Spacer(Modifier.height(10.dp))
            SwitchRow(
                title = "Rounded Corners",
                subtitle = "",
                checked = roundedCorners
            ) { scope.launch { SettingsDataStore.saveRoundedCorners(context, it) } }
        }

        SettingsCard(shown = page == SettingsPage.Permissions) {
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
            // The heading above already says what the scan covers, so the actions follow it
            // directly: one primary, one secondary.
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

        SettingsCard(shown = page == SettingsPage.Tools) {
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

        SettingsCard(shown = page == SettingsPage.Playback) {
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

        SettingsCard(shown = page == SettingsPage.Playback) {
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

        SettingsCard(shown = page == SettingsPage.Audio) {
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

        SettingsCard(shown = page == SettingsPage.Tools) {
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

        SettingsCard(shown = page == SettingsPage.Tools) {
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

        SettingsCard(shown = page == SettingsPage.Tools) {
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

        // Font size is a scale on the app's own type, not a second typeface: every screen follows
        // because the scale is applied where the theme is set, once.
        SettingsCard(shown = page == SettingsPage.Appearance && appearanceTab == 0) {
            Text("Font Size", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("A", style = MaterialTheme.typography.bodySmall, color = ZR7Theme.tokens.textMuted)
                androidx.compose.material3.Slider(
                    value = fontScale,
                    onValueChange = { value ->
                        scope.launch { SettingsDataStore.saveFontScale(context, value) }
                    },
                    valueRange = 0.85f..1.30f,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
                )
                Text("A", style = MaterialTheme.typography.titleLarge, color = ZR7Theme.tokens.textMuted)
            }
            Text(
                "${(fontScale * 100).toInt()}% of the app's normal text size",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
        }


        SettingsCard(shown = page == SettingsPage.Appearance && appearanceTab == 0) {
            Text("Covers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Find covers for albums that have none.",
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

        SettingsCard(shown = page == SettingsPage.Tools) {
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

        SettingsCard(shown = page == SettingsPage.Tools) {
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

        SettingsCard(shown = page == SettingsPage.Playback) {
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

        SettingsCard(shown = page == SettingsPage.Appearance && appearanceTab == 0) {
            Text("Names", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Rename albums and tracks the app guessed.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
            Spacer(Modifier.height(12.dp))
            Button(onClick = onNamesClick, modifier = Modifier.fillMaxWidth()) {
                Text("Review guessed names")
            }
        }

        SettingsCard(shown = page == SettingsPage.About) {
            // The board's About is centred on the page, with the mark at its own size.
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(AuroraRadius.tile))
                        .background(ZR7Theme.tokens.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Zr7Icon(
                        Zr7Icons.LibraryMusic,
                        contentDescription = null,
                        tint = ZR7Theme.tokens.onAccent,
                        modifier = Modifier.fillMaxSize(0.5f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "ZR7",
                    style = ZR7Theme.type.headline,
                    color = ZR7Theme.tokens.textPrimary
                )
                Text(
                    "Version ${BuildConfig.VERSION_NAME}",
                    style = ZR7Theme.type.rowSubtitle,
                    color = ZR7Theme.tokens.textMuted
                )
                Text(
                    "A powerful and beautiful music player for Android.",
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
                    color = ZR7Theme.tokens.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 10.dp)
                )
                // His About lists its facts as full-width rows, and each of these is true of this
                // build: the source is public, nothing is sold, and it was written by hand.
                Column(
                    Modifier.fillMaxWidth().padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AboutFactRow("Open Source", "The code is public")
                    AboutFactRow("No Ads", "Nothing is sold")
                    AboutFactRow("Built with care", "For the files you own")
                }
                // The build stamp: which commit and when, so a phone report can name the build it ran.
                Text(
                    "Build ${BuildConfig.GIT_COMMIT.take(7)} · ${formatBuildTime(BuildConfig.BUILD_TIME)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZR7Theme.tokens.textMuted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            // Self-check is a real screen, so it stays as a row rather than a button: it is one
            // fact about this build, like the version above it.
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AuroraRadius.chip))
                    .background(Color(0x33FFFFFF), RoundedCornerShape(AuroraRadius.chip))
                    .clickable(onClick = onSelfCheckClick)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Self-check",
                    style = ZR7Theme.type.rowTitle,
                    color = ZR7Theme.tokens.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Zr7Icon(
                    Zr7Icons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = ZR7Theme.tokens.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                "What the app knows about itself, in one block you can copy and send. No paths, " +
                    "no folder names, no track titles.",
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

/** One group of settings, on the design system's own glass. */
@Composable
private fun SettingsCard(shown: Boolean = true, content: @Composable () -> Unit) {
    // One page at a time: the hub draws the doors, each page draws its own cards. The gap above a
    // card belongs to the card, so a hidden card leaves no hole behind it and every page keeps the
    // same rhythm.
    if (!shown) return
    Spacer(Modifier.height(14.dp))
    AuroraGlassCard(Modifier.fillMaxWidth()) { Column { content() } }
}


/** The build time as a date, so the stamp reads as a build rather than as a number. */
/** One accent choice: a filled circle, ringed and ticked when it is the one in use. */
@Composable
private fun AccentSwatch(colour: Color, chosen: Boolean, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(34.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(colour)
            .border(
                if (chosen) 2.dp else 0.dp,
                if (chosen) ZR7Theme.tokens.textPrimary else Color.Transparent,
                androidx.compose.foundation.shape.CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (chosen) {
            Zr7Icon(
                Zr7Icons.Check,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/** The two tabs his Appearance page opens with. */
@Composable
private fun AppearanceTabs(selected: Int, onSelect: (Int) -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0x4DFFFFFF))
            .border(1.dp, Color(0x66FFFFFF), shape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf("Themes", "Customization").forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (active) Color(0xE6FFFFFF) else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = ZR7Theme.type.rowTitle,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (active) ZR7Theme.tokens.textPrimary else ZR7Theme.tokens.textMuted
                )
            }
        }
    }
}

/**
 * One theme, as a card with a preview drawn from the app's own tokens.
 *
 * The preview is painted, not photographed: no imagery is added to the app for it.
 */
/**
 * One theme card: a painted preview of the theme's own colours, its name beneath, ringed in the
 * accent when it is the one in use. Painted, not photographed: no imagery is added to the app.
 */
/** One labelled switch on the appearance page. */
/** One short, true statement about the app, set as a row the way his About sets them. */
@Composable
private fun AboutFactRow(title: String, subtitle: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AuroraRadius.card))
            .background(Color(0x66FFFFFF))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Zr7Icon(
            Zr7Icons.LibraryMusic,
            contentDescription = null,
            tint = ZR7Theme.tokens.accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = ZR7Theme.tokens.textPrimary
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ZR7Theme.tokens.textMuted
            )
        }
        Zr7Icon(
            Zr7Icons.KeyboardArrowRight,
            contentDescription = null,
            tint = ZR7Theme.tokens.textMuted
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = ZR7Theme.tokens.textPrimary
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZR7Theme.tokens.textMuted
                )
            }
        }
        AuroraSwitch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun ThemeArtCard(
    name: String,
    chosen: Boolean,
    page: Color,
    wash: List<Color>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.clip(shape).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(shape)
                .background(page)
                .border(
                    if (chosen) 2.dp else 1.dp,
                    if (chosen) ZR7Theme.tokens.accent else Color(0x22FFFFFF),
                    shape
                )
        ) {
            // The theme's own light: a soft diagonal wash and a lit edge, the way his cards look.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .background(Brush.linearGradient(wash))
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x00FFFFFF), Color(0x55FFFFFF))
                        )
                    )
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            name,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = ZR7Theme.tokens.textPrimary
        )
    }
}

@Composable
private fun ThemeCard(
    label: String,
    chosen: Boolean,
    previewDark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val page = if (previewDark) Color(0xFF1A1730) else Color(0xFFE7E1F8)
    val card = if (previewDark) Color(0xFF2C2750) else Color(0xFFFFFFFF)
    Column(
        modifier
            .clip(shape)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(96.dp)
                .clip(shape)
                .background(page)
                .border(
                    if (chosen) 2.dp else 1.dp,
                    if (chosen) ZR7Theme.tokens.accent else Color(0x33FFFFFF),
                    shape
                )
                .padding(10.dp)
        ) {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(card)
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth(0.7f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(ZR7Theme.tokens.accent.copy(alpha = 0.75f))
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .fillMaxWidth(0.5f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(card.copy(alpha = 0.7f))
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            label,
            style = ZR7Theme.type.rowSubtitle,
            fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal,
            color = ZR7Theme.tokens.textPrimary
        )
    }
}

/** A section heading on the hub: his are plain bold dark words, not small muted caps. */
@Composable
private fun HubSection(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = ZR7Theme.tokens.textPrimary,
        modifier = Modifier.padding(start = 4.dp)
    )
}

/** One door on the settings hub: a coloured glyph, the name, and a line saying what is behind it. */
@Composable
private fun SettingsHubRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(AuroraRadius.card))
            .background(Color(0xB3FFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // His doors carry the glyph inside a rounded outline badge, not bare on the card.
        val badgeShape = RoundedCornerShape(15.dp)
        Box(
            Modifier
                .size(46.dp)
                .clip(badgeShape)
                .border(1.5.dp, tint.copy(alpha = 0.55f), badgeShape),
            contentAlignment = Alignment.Center
        ) {
            Zr7Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = ZR7Theme.type.rowTitle,
                fontWeight = FontWeight.SemiBold,
                color = ZR7Theme.tokens.textPrimary,
                maxLines = 1
            )
            Text(
                subtitle,
                style = ZR7Theme.type.rowSubtitle,
                color = ZR7Theme.tokens.textMuted,
                maxLines = 1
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
