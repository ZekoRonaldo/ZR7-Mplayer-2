package com.example.audioplayer.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.SuccessResult
import com.example.audioplayer.audio.PlaybackController
import com.example.audioplayer.data.AppDatabase
import com.example.audioplayer.data.MediaStoreScanner
import com.example.audioplayer.data.PlaylistEntity
import com.example.audioplayer.data.PlaylistTrackCrossRef
import com.example.audioplayer.data.PlaylistRepositoryImpl
import com.example.audioplayer.data.TrackEntity
import com.example.audioplayer.data.TrackRepositoryImpl
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.domain.Track
import com.example.audioplayer.ui.AudioPlayerTheme
import com.example.audioplayer.ui.AuroraBackground
import com.example.audioplayer.ui.AuroraBackdrop
import com.example.audioplayer.ui.DarkGlassTheme
import com.example.audioplayer.ui.EqualizerScreen
import com.example.audioplayer.ui.FoldersScreen
import com.example.audioplayer.ui.GlassBottomBar
import com.example.audioplayer.ui.HistoryScreen
import com.example.audioplayer.ui.AudioEffectsScreen
import com.example.audioplayer.ui.AudioInfoScreen
import com.example.audioplayer.ui.BrowseScreen
import com.example.audioplayer.ui.LibraryScreen
import com.example.audioplayer.ui.MoreScreen
import com.example.audioplayer.ui.PlaylistScreen
import com.example.audioplayer.ui.QueueScreen
import com.example.audioplayer.ui.SearchScreen
import com.example.audioplayer.ui.LyricsScreen
import com.example.audioplayer.ui.SettingsPage
import com.example.audioplayer.ui.SettingsScreen
import com.example.audioplayer.ui.SleepTimerScreen
import com.example.audioplayer.ui.SplashScreen
import com.example.audioplayer.ui.MainViewModel
import com.example.audioplayer.ui.NowPlayingScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Base64

/**
 * Renders the app's own screens and writes them out as PNGs.
 *
 * These are the real composables with the real theme, drawn by Compose on the JVM under
 * Robolectric with its native graphics mode, so what comes out is the app as it lays itself out,
 * not a drawing of it. It is still not his phone: blur, the system font and actual playback only
 * happen on hardware.
 *
 * Covers are drawn in code and handed to the image loader, because the image loader cannot decode
 * his files in a test. A gradient tile with a glyph is enough to judge a redesign and is honest
 * about being a stand-in for a cover.
 *
 * The PNG goes into build/screenshots and is also printed as base64, because the account's Actions
 * artifact storage is full and the build log is the one channel that always works.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenCaptureTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** The player, as far as a screen can see it: nothing plays, and nothing needs to. */
    private class SilentPlayer : PlaybackController {
        override val playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
        override val positionMs = MutableStateFlow(0L)
        override val durationMs = MutableStateFlow(0L)
        override val diagnostics = MutableStateFlow("path=test queue=0")
        override val queue = MutableStateFlow<List<Track>>(emptyList())
        override val queueIndex = MutableStateFlow(-1)
        override val speed = MutableStateFlow(1f)
        override fun loadTrack(track: Track, autoPlay: Boolean) {
            // The fake reports a real queue so the Queue screen has rows to draw: six entries, the
            // first one playing, which is what his board shows.
            queue.value = listOf(track)
            queueIndex.value = 0
            playbackState.value = PlaybackState.Playing(track, 0L)
        }
        override fun loadQueue(tracks: List<Track>, startIndex: Int, autoPlay: Boolean) {
            queue.value = tracks
            queueIndex.value = startIndex
            tracks.getOrNull(startIndex)?.let { playbackState.value = PlaybackState.Playing(it, 0L) }
        }
        override fun play() = Unit
        override fun pause() = Unit
        override fun seekTo(positionMs: Long) = Unit
        override fun playNext(track: Track) = Unit
        override fun removeFromQueue(index: Int) = Unit
        override fun moveInQueue(from: Int, to: Int) = Unit
        override fun setSpeed(speed: Float) = Unit
        override fun setCrossfadeSeconds(seconds: Int) = Unit
        override fun setGain(gain: Float) = Unit
        override fun seekToNext() = Unit
        override fun seekToPrevious() = Unit
        override fun setRepeatMode(repeatMode: Int) = Unit
        override fun setShuffleModeEnabled(enabled: Boolean) = Unit
    }

    /**
     * A cover, drawn here rather than loaded from disk.
     *
     * Two stops of one hue, a soft light behind the glyph and a play mark on top: a tile that reads
     * as a cover at a glance without pretending to be a photograph of an album sleeve.
     */
    private fun coverTile(context: Context, key: String): BitmapDrawable {
        val size = 512
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val side = size.toFloat()
        val hue = 205f + (Math.abs(key.hashCode()) % 62).toFloat()
        val start = Color.HSVToColor(floatArrayOf(hue, 0.32f, 0.74f))
        val end = Color.HSVToColor(floatArrayOf((hue + 26f) % 360f, 0.28f, 0.94f))
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        fill.shader = LinearGradient(0f, 0f, side, side, start, end, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, side, side, fill)
        val light = Paint(Paint.ANTI_ALIAS_FLAG)
        light.shader = RadialGradient(
            side * 0.42f, side * 0.28f, side * 0.72f,
            Color.argb(120, 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, side, side, light)
        // No glyph on the tile. It used to carry a play mark, which made every capture read as if
        // the screen had a play button in the artwork; the tile only has to stand in for a cover.
        return BitmapDrawable(context.resources, bitmap)
    }

    /** Gives every image request a drawn tile instead of a file, which a test cannot decode. */
    private fun installCoverLoader(context: Context) {
        Coil.setImageLoader(
            ImageLoader.Builder(context)
                .components {
                    add(Interceptor { chain ->
                        val request = chain.request
                        SuccessResult(
                            drawable = coverTile(context, request.data.toString()),
                            request = request,
                            dataSource = DataSource.MEMORY
                        )
                    })
                }
                .build()
        )
    }

    private fun libraryTracks(): List<TrackEntity> = listOf(
        entity("Balaya", "Amadou Balake", "Live", 214_000L, "/music/balaya.mp3", "balaya", favourite = true),
        entity("Nour El Ain", "Amr Diab", "Nour El Ain", 289_000L, "/music/nour.mp3", "nour"),
        entity("Tamally Maak", "Amr Diab", "Tamally Maak", 265_000L, "/music/tamally.mp3", "tamally"),
        entity("Starboy", "The Weeknd", "Starboy", 230_000L, "/music/starboy.mp3", "starboy"),
        entity("Fix You", "Coldplay", "X&Y", 295_000L, "/music/fixyou.mp3", "fixyou"),
        entity("Habibi", "Ali Hassan", "Habibi", 201_000L, "/music/habibi.mp3", "habibi")
    )

    /**
     * A real audio file and a real .lrc for a seeded track, both in a temp folder.
     *
     * The words are written for the capture; they are not taken from any recording.
     */
    private fun captureAudio(path: String): String {
        val dir = File(System.getProperty("java.io.tmpdir") ?: "/tmp", "zr7-capture").apply { mkdirs() }
        val audio = File(dir, File(path).name).apply { if (!exists()) writeBytes(ByteArray(0)) }
        val lrc = File(dir, audio.nameWithoutExtension + ".lrc")
        if (!lrc.exists()) {
            lrc.writeText(
                "[00:00.00]Every line of a song\n" +
                    "[00:06.00]sits here while it is sung\n" +
                    "[00:12.00]one thought at a time\n" +
                    "[00:18.00]held in the middle of the screen\n" +
                    "[00:24.00]and the next line waiting\n" +
                    "[00:30.00]under the one before\n"
            )
        }
        return audio.absolutePath
    }

    private fun entity(
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        path: String,
        cover: String,
        favourite: Boolean = false
    ) = TrackEntity(
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        // Every seeded track gets a real file and a real .lrc in a temp folder, so the screens that
        // read the file (Lyrics) have something true to read instead of an empty state.
        filePath = captureAudio(path),
        albumArtUri = "artwork://" + cover,
        genre = "Arabic",
        dateAdded = 1_700_000_000_000L,
        isFavorite = favourite,
        relativePath = "Music/" + artist,
        playCount = if (favourite) 7 else 0
    )

    private class Seeded(
        val database: AppDatabase,
        val viewModel: MainViewModel,
        val track: Track
    )

    /**
     * A library of six tracks, a player that reports a real position, and the screen's view model.
     *
     * Six rows is enough for the list to run past the fold, which is where a redesign has to hold
     * up. The position is mid-track so the scrubber is not sitting at zero.
     */
    private fun seeded(context: Context): Seeded {
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        runBlocking { database.trackDao().insertTracks(libraryTracks()) }
        // Placeholder playlists so the Playlists screen is captured with cards on it. Names and
        // dates only: nothing here is his, and no image is attached to any of them.
        runBlocking {
            val ids = database.playlistDao().insertPlaylists(
                listOf(
                    PlaylistEntity(name = "Chill Vibes", coverArtUri = null, createdAt = 1_700_000_000_000L, emoji = "🌴"),
                    PlaylistEntity(name = "Workout", coverArtUri = null, createdAt = 1_699_000_000_000L, emoji = "💪"),
                    PlaylistEntity(name = "Road Trip", coverArtUri = null, createdAt = 1_698_000_000_000L, emoji = "🚗")
                )
            )
            // Entries so the cards carry a real count, read through the same query the app uses.
            var position = 0
            for (id in ids) {
                for (trackId in 1L..3L) {
                    database.playlistDao().insertPlaylistTrack(
                        PlaylistTrackCrossRef(playlistId = id, trackId = trackId, position = position++)
                    )
                }
            }
        }
        val player = SilentPlayer()
        player.durationMs.value = 265_000L
        player.positionMs.value = 78_000L
        val viewModel = MainViewModel(
            trackRepository = TrackRepositoryImpl(database.trackDao()),
            exoPlayer = player,
            mediaStoreScanner = MediaStoreScanner(context),
            playlistRepository = PlaylistRepositoryImpl(database.playlistDao()),
            context = context
        )
        // A real file on disk with a real .lrc beside it, so the Lyrics screen has lines to lay
        // out instead of a "loading" line. The words are written for the capture, not taken from
        // any recording.
        val musicDir = File(context.cacheDir, "capture-music").apply { mkdirs() }
        val audioFile = File(musicDir, "tamally.mp3").apply { writeBytes(ByteArray(0)) }
        File(musicDir, "tamally.lrc").writeText(
            "[00:00.00]Every line of a song\n" +
                "[00:08.00]sits here while it is sung\n" +
                "[00:16.00]one thought at a time\n" +
                "[00:24.00]held in the middle of the screen\n" +
                "[00:32.00]and the next line waiting\n" +
                "[00:40.00]under the one before\n" +
                "[00:48.00]the words move when the music does\n" +
                "[00:56.00]a beat behind the voice\n" +
                "[01:04.00]then they take the middle\n" +
                "[01:12.00]and hold it for a moment\n" +
                "[01:20.00]before the next one comes\n" +
                "[01:28.00]to take its place\n" +
                "[01:36.00]and so the page keeps moving\n" +
                "[01:44.00]line after line after line\n"
        )
        val track = Track(
            id = 3,
            title = "Tamally Maak",
            artist = "Amr Diab",
            album = "Tamally Maak",
            durationMs = 265_000L,
            filePath = audioFile.absolutePath,
            albumArtUri = "artwork://tamally",
            genre = "Arabic",
            dateAdded = 1_700_000_000_000L,
            isFavorite = true
        )
        return Seeded(database, viewModel, track)
    }

    /**
     * Waits for the scan to settle, then lets the animations run on.
     *
     * The screen shimmers its skeleton until the scan has finished and an endless animation never
     * lets Compose go idle, so nothing here waits for idleness: the clock is driven by hand and the
     * view is drawn straight to a bitmap.
     */
    private fun settle(viewModel: MainViewModel) {
        val deadline = System.currentTimeMillis() + 20_000
        while ((viewModel.tracks.value.isEmpty() || viewModel.isLoading.value) &&
            System.currentTimeMillis() < deadline
        ) {
            Thread.sleep(50)
        }
        compose.mainClock.advanceTimeBy(1_000)
    }

    @Test
    fun splashScreenAsItLooksToday() {
        val context = RuntimeEnvironment.getApplication()
        val seed = seeded(context)
        try {
            installCoverLoader(context)
            compose.mainClock.autoAdvance = false
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackground { SplashScreen(onFinished = {}) }
                }
            }
            compose.mainClock.advanceTimeBy(600)
            capture("splash")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun libraryScreenAsItLooksToday() {
        val context = RuntimeEnvironment.getApplication()
        val seed = seeded(context)
        try {
            installCoverLoader(context)
            compose.mainClock.autoAdvance = false
            compose.setContent {
                // The app's own theme, then the shell the app puts around every screen.
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        // The home screen with the app's own bottom bar under it, not a drawing
                        // of one: the bar is the same composable the app shows.
                        Column(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f)) { LibraryScreen(seed.viewModel) }
                            GlassBottomBar(currentRoute = "library", onNavigate = {})
                        }
                    }
                }
            }
            settle(seed.viewModel)
            capture("library")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun nowPlayingScreenAsItLooksToday() {
        val context = RuntimeEnvironment.getApplication()
        val seed = seeded(context)
        try {
            installCoverLoader(context)
            compose.mainClock.autoAdvance = false
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        // Now Playing is the dark screen, exactly as the app opens it.
                        DarkGlassTheme {
                            NowPlayingScreen(viewModel = seed.viewModel, track = seed.track, onOpenQueue = {})
                        }
                    }
                }
            }
            settle(seed.viewModel)
            capture("now-playing")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun audioEffectsScreenAsItLooksToday() {
        val context = RuntimeEnvironment.getApplication()
        val seed = seeded(context)
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        AudioEffectsScreen(onBack = {})
                    }
                }
            }
            settle(seed.viewModel)
            capture("audio-effects")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun equalizerScreenAsItLooksToday() {
        val context = RuntimeEnvironment.getApplication()
        val seed = seeded(context)
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        // The equalizer in the app's shell, with the bar the app shows under it.
                        // A pushed screen: no bottom bar, its own back arrow, the way the app
                        // opens it. preview = true draws the faders in their active colours,
                        // because the harness has no audio effects and the picture should show
                        // the design rather than the harness's missing hardware.
                        EqualizerScreen(onBack = {}, preview = true)
                    }
                }
            }
            settle(seed.viewModel)
            capture("equalizer")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun searchScreenAsItLooksToday() {
        val context = RuntimeEnvironment.getApplication()
        val seed = seeded(context)
        try {
            installCoverLoader(context)
            compose.mainClock.autoAdvance = false
            seed.viewModel.setSearchQuery("ha")
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        Column(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f)) {
                                SearchScreen(viewModel = seed.viewModel)
                            }
                            GlassBottomBar(currentRoute = "search", onNavigate = {})
                        }
                    }
                }
            }
            settle(seed.viewModel)
            capture("search")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun moreScreenAsItLooksToday() {
        val context = RuntimeEnvironment.getApplication()
        val seed = seeded(context)
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        Column(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f)) { MoreScreen(onNavigate = {}) }
                            GlassBottomBar(currentRoute = "more", onNavigate = {})
                        }
                    }
                }
            }
            settle(seed.viewModel)
            capture("more")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun playlistsScreenAsItLooksToday() {
        val context = RuntimeEnvironment.getApplication()
        val seed = seeded(context)
        try {
            installCoverLoader(context)
            compose.mainClock.autoAdvance = false
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        Column(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f)) { PlaylistScreen(seed.viewModel) }
                            // The app draws this fade above the bar, so the capture carries it too:
                            // without it the last card looks cut off by a hard line.
                            Box(
                                Modifier.fillMaxWidth().height(22.dp).background(
                                    Brush.verticalGradient(
                                        listOf(
                                            androidx.compose.ui.graphics.Color(0x00FBFAFE),
                                            androidx.compose.ui.graphics.Color(0xF2FBFAFE)
                                        )
                                    )
                                )
                            )
                            GlassBottomBar(currentRoute = "playlists", onNavigate = {})
                        }
                    }
                }
            }
            settle(seed.viewModel)
            capture("playlists")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun foldersScreenAsItLooksToday() {
        val context = RuntimeEnvironment.getApplication()
        val seed = seeded(context)
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        Column(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f)) {
                                FoldersScreen(seed.viewModel, onBack = {})
                            }
                        }
                    }
                }
            }
            settle(seed.viewModel)
            capture("folders")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun audioInfoScreenAsItLooksToday() {
        val context = RuntimeEnvironment.getApplication()
        val seed = seeded(context)
        try {
            installCoverLoader(context)
            compose.mainClock.autoAdvance = false
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        Column(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f)) {
                                AudioInfoScreen(seed.viewModel, track = seed.track, onBack = {})
                            }
                        }
                    }
                }
            }
            settle(seed.viewModel)
            capture("audio-info")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun appearanceScreenAsItLooksToday() {
        val context = RuntimeEnvironment.getApplication()
        val seed = seeded(context)
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        Column(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f)) {
                                SettingsScreen(
                                    seed.viewModel,
                                    page = SettingsPage.Appearance,
                                    onBack = {}
                                )
                            }
                        }
                    }
                }
            }
            settle(seed.viewModel)
            capture("appearance")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun appearanceCustomizationAsItLooksToday() {
        val context = RuntimeEnvironment.getApplication()
        val seed = seeded(context)
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        Column(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f)) {
                                SettingsScreen(
                                    seed.viewModel,
                                    page = SettingsPage.Appearance,
                                    initialAppearanceTab = 1,
                                    onBack = {}
                                )
                            }
                        }
                    }
                }
            }
            settle(seed.viewModel)
            capture("appearance-customization")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun aboutPageAsItLooksToday() {
        val seed = seeded(RuntimeEnvironment.getApplication())
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        Box(Modifier.fillMaxSize()) {
                            SettingsScreen(seed.viewModel, page = SettingsPage.About, onBack = {})
                        }
                    }
                }
            }
            settle(seed.viewModel)
            capture("about")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun lyricsScreenAsItLooksToday() {
        val seed = seeded(RuntimeEnvironment.getApplication())
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        // Lyrics is pushed: back arrow, no bottom bar.
                        Box(Modifier.fillMaxSize()) { LyricsScreen(seed.viewModel, onBack = {}) }
                    }
                }
            }
            // A track has to be playing for the screen to have anything to show; the seeded track
            // has a real .lrc beside it, so the capture lays out real lines.
            seed.viewModel.playTrack(seed.track, listOf(seed.track))
            settle(seed.viewModel)
            // The screen loads its lines from the .lrc through an IO coroutine, which a capture
            // clock never settles, so the parsed file is handed to the repository directly.
            val lrcFile = File(seed.track.filePath).let { File(it.parentFile, it.nameWithoutExtension + ".lrc") }
            if (lrcFile.isFile) {
                com.example.audioplayer.lyrics.LyricsRepository.getInstance(RuntimeEnvironment.getApplication())
                    .seedLyrics(seed.track.id, com.example.audioplayer.lyrics.LyricsParser().parse(lrcFile.readText()))
            }
            settle(seed.viewModel)
            capture("lyrics")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun settingsScreenAsItLooksToday() {
        val context = RuntimeEnvironment.getApplication()
        val seed = seeded(context)
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        Column(Modifier.fillMaxSize()) {
                            // Settings is pushed from More with its own back arrow and no bar, so
                            // the capture shows what the app shows.
                            Box(Modifier.weight(1f)) {
                                SettingsScreen(seed.viewModel, onBack = {})
                            }
                        }
                    }
                }
            }
            settle(seed.viewModel)
            capture("settings")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun sleepTimerScreenAsItLooksToday() {
        val seed = seeded(RuntimeEnvironment.getApplication())
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        // Sleep Timer is a pushed screen now, so the capture has no bottom bar.
                        Box(Modifier.fillMaxSize()) { SleepTimerScreen() }
                    }
                }
            }
            settle(seed.viewModel)
            capture("sleep-timer")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun historyScreenAsItLooksToday() {
        val seed = seeded(RuntimeEnvironment.getApplication())
        try {
            compose.mainClock.autoAdvance = false
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        Column(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f)) { HistoryScreen(seed.viewModel) }
                            GlassBottomBar(currentRoute = "history", onNavigate = {})
                        }
                    }
                }
            }
            settle(seed.viewModel)
            capture("history")
        } finally {
            seed.database.close()
        }
    }

    @Test
    fun queueScreenAsItLooksToday() {
        val seed = seeded(RuntimeEnvironment.getApplication())
        try {
            // A queue of the six seeded tracks, first one playing, so the screen has rows.
            // No cover on these, so the capture shows the seeded gradient tile the lists use
            // rather than the harness's fake cover loader painting over it.
            val library = seed.viewModel.tracks.value.map { it.copy(albumArtUri = null) }
            runBlocking {
                seed.viewModel.playTrack(library.firstOrNull() ?: seed.track, library)
            }
            compose.mainClock.autoAdvance = false
            compose.setContent {
                AudioPlayerTheme(darkTheme = true) {
                    AuroraBackdrop {
                        Column(Modifier.fillMaxSize()) {
                            // Queue is a pushed screen now: back arrow, no bar, as the app shows it.
                            Box(Modifier.weight(1f)) { QueueScreen(seed.viewModel) }
                        }
                    }
                }
            }
            settle(seed.viewModel)
            capture("queue")
        } finally {
            seed.database.close()
        }
    }

    /**
     * Draws the app's own content straight to a bitmap.
     *
     * The content view, not the whole window: the window carries a title bar in a test that a phone
     * never shows, and it would sit over the top of the screen in every capture.
     */
    private fun drawWindow(): Bitmap {
        val content = compose.activity.findViewById<ViewGroup>(android.R.id.content)
        val decor = if (content.childCount > 0) content.getChildAt(0) else content
        if (decor.width == 0 || decor.height == 0) {
            decor.measure(
                View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY)
            )
            decor.layout(0, 0, decor.measuredWidth, decor.measuredHeight)
        }
        val bitmap = Bitmap.createBitmap(
            decor.width.coerceAtLeast(1),
            decor.height.coerceAtLeast(1),
            Bitmap.Config.ARGB_8888
        )
        decor.draw(Canvas(bitmap))
        return bitmap
    }

    private fun capture(name: String) {
        val bitmap = drawWindow()
        val dir = File("build/screenshots").apply { mkdirs() }
        val file = File(dir, name + ".png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SCREENSHOT " + name + " " + file.length() + " bytes " + bitmap.width + "x" + bitmap.height)
        // A third-size copy as well, and only the copy is printed as base64. The full render is
        // 1233 px wide and several megabytes; printing it turned every CI log into a multi-megabyte
        // wall that had to be scraped back out. The full PNG goes to the release assets, the copy
        // is what is read from the log.
        val small = Bitmap.createScaledBitmap(bitmap, bitmap.width / 3, bitmap.height / 3, true)
        val smallFile = File(dir, name + "-small.png")
        smallFile.outputStream().use { small.compress(Bitmap.CompressFormat.PNG, 95, it) }
        val encoded = Base64.getEncoder().encodeToString(smallFile.readBytes())
        println("SCREENSHOT_BASE64_BEGIN " + name)
        var from = 0
        while (from < encoded.length) {
            val to = minOf(from + 100_000, encoded.length)
            println(encoded.substring(from, to))
            from = to
        }
        println("SCREENSHOT_BASE64_END " + name)
    }
}
