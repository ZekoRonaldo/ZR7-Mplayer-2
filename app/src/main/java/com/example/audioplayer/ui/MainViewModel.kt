package com.example.audioplayer.ui


import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audioplayer.audio.PlaybackController
import com.example.audioplayer.audio.startIndexFor
import com.example.audioplayer.data.FolderScope
import com.example.audioplayer.data.FolderState
import com.example.audioplayer.data.MediaStoreScanner
import com.example.audioplayer.data.AlbumEnricher
import com.example.audioplayer.data.BookmarkRepository
import com.example.audioplayer.data.CustomListRepository
import com.example.audioplayer.data.LoudnessMeter
import com.example.audioplayer.data.RadioStationRepository
import com.example.audioplayer.data.LoudnessRepository
import com.example.audioplayer.data.MetadataEnricher
import com.example.audioplayer.data.MetadataOverrides
import com.example.audioplayer.data.MetadataOverridesRepository
import com.example.audioplayer.data.ReplayGainReader
import com.example.audioplayer.data.AlbumArtworkEntity
import com.example.audioplayer.data.ArtworkRepository
import com.example.audioplayer.data.BackupRepository
import com.example.audioplayer.domain.ArtworkKey
import com.example.audioplayer.domain.CoverSearch
import com.example.audioplayer.domain.LibraryNames
import com.example.audioplayer.domain.BatchAdd
import com.example.audioplayer.domain.Bookmark
import com.example.audioplayer.domain.CoverFetch
import com.example.audioplayer.domain.CoverFetchState
import com.example.audioplayer.domain.CustomLists
import com.example.audioplayer.domain.Duplicates
import com.example.audioplayer.domain.LibraryBrowse
import com.example.audioplayer.domain.Bookmarks
import com.example.audioplayer.domain.Loudness
import com.example.audioplayer.domain.RadioStation
import com.example.audioplayer.domain.RadioStationRules
import com.example.audioplayer.domain.SmartShuffle
import com.example.audioplayer.domain.LibraryBackup
import com.example.audioplayer.domain.LibrarySearch
import com.example.audioplayer.domain.LibrarySort
import com.example.audioplayer.domain.M3uPlaylist
import com.example.audioplayer.domain.PlaybackSpeed
import com.example.audioplayer.domain.PlaylistAdd
import com.example.audioplayer.domain.PlayCounts
import com.example.audioplayer.data.TagReader
import com.example.audioplayer.data.TrackOverrideEntity
import com.example.audioplayer.data.MergePlan
import com.example.audioplayer.data.ScanReport
import com.example.audioplayer.data.ScanResult
import com.example.audioplayer.data.MusicFolderStore
import com.example.audioplayer.data.PlaylistEntity
import com.example.audioplayer.data.PlaylistCoverStore
import com.example.audioplayer.data.PlaylistRepository
import com.example.audioplayer.data.SettingsDataStore
import com.example.audioplayer.data.PlaylistTrackCrossRef
import com.example.audioplayer.domain.PlaybackOptions
import com.example.audioplayer.domain.VisualizerStyle
import com.example.audioplayer.domain.PlaybackState
import com.example.audioplayer.domain.Track
import com.example.audioplayer.domain.UnavailableTracks
import com.example.audioplayer.data.TrackEntity
import com.example.audioplayer.data.TrackRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class MainViewModel @Inject constructor(
    private val trackRepository: TrackRepository,
    private val exoPlayer: PlaybackController,
    private val mediaStoreScanner: MediaStoreScanner,
    private val playlistRepository: PlaylistRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {


    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks.asStateFlow()


    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()


    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()


    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()


    private val _favouritesOnly = MutableStateFlow(false)
    val favouritesOnly: StateFlow<Boolean> = _favouritesOnly.asStateFlow()


    /**
     * What the library screen shows: the whole library, narrowed by the search text and by the
     * favourites filter when either is on.
     */
    private val _sortOrder = MutableStateFlow(LibrarySort.Order.ARTIST)

    /** The order the library is shown in, restored from the store and saved when he changes it. */
    val sortOrder: StateFlow<LibrarySort.Order> = _sortOrder.asStateFlow()


    val visibleTracks: StateFlow<List<Track>> =
        combine(_tracks, _searchQuery, _favouritesOnly, _sortOrder) { tracks, query, favouritesOnly, order ->
            val filtered = if (favouritesOnly) tracks.filter { it.isFavorite } else tracks
            val text = query.trim()
            val matched = if (text.isEmpty()) {
                filtered
            } else {
                filtered.filter { track ->
                    track.title.contains(text, ignoreCase = true) ||
                        track.artist.contains(text, ignoreCase = true) ||
                        track.album.contains(text, ignoreCase = true)
                }
            }
            LibrarySort.apply(matched, order)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())


    /** The playback route and what it holds, shown on the Now Playing screen. */
    val diagnostics: StateFlow<String> = exoPlayer.diagnostics


    val positionMs: StateFlow<Long> = exoPlayer.positionMs

    /** The speed playback is running at. It lasts for the session and is never written down. */
    val speed: StateFlow<Float> = exoPlayer.speed

    /** The queue as the player holds it, so a screen can show what is coming next. */
    val queue: StateFlow<List<Track>> = exoPlayer.queue

    /** Which item of the queue is playing, or -1 when nothing is. */
    val queueIndex: StateFlow<Int> = exoPlayer.queueIndex
    val durationMs: StateFlow<Long> = exoPlayer.durationMs


    private val _playlists = MutableStateFlow<List<PlaylistEntity>>(emptyList())
    val playlists: StateFlow<List<PlaylistEntity>> = _playlists.asStateFlow()


    private val _showAlbumArt = MutableStateFlow(true)

    /**
     * Whether the app draws album art.
     *
     * Off hides the sleeves in every list and the cover behind Now Playing, and nothing else: the
     * tracks, their names and their playback are untouched.
     */
    val showAlbumArt: StateFlow<Boolean> = _showAlbumArt.asStateFlow()

    private val _playlistCounts = MutableStateFlow<Map<Long, Int>>(emptyMap())

    /**
     * How many songs each playlist holds, keyed by playlist id.
     *
     * Read from one grouped query rather than one per card, so a screen with twenty playlists still
     * costs one read and a card can say "(248 songs)" the way his board does.
     */
    val playlistCounts: StateFlow<Map<Long, Int>> = _playlistCounts.asStateFlow()

    private val _playlistTracks = MutableStateFlow<List<Track>>(emptyList())
    val playlistTracks: StateFlow<List<Track>> = _playlistTracks.asStateFlow()


    /**
     * Everything the search box can reach, in one place: tracks, albums, artists, folders and
     * playlists. The library list itself keeps its own filtering, so an empty box behaves exactly as
     * it did before.
     */
    val searchResults: StateFlow<LibrarySearch.Results> =
        combine(_tracks, _searchQuery, _playlists) { tracks, query, playlists ->
            LibrarySearch.search(
                query = query,
                tracks = tracks,
                playlists = playlists.map { LibrarySearch.Named(it.id, it.name) }
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, LibrarySearch.Results())


    /**
     * Playlists whose name matches what he is typing.
     *
     * Search reaching only the tracks would leave a playlist he named himself unfindable, so the
     * library screen shows these above the track results and opens one when it is tapped.
     */
    val playlistMatches: StateFlow<List<PlaylistEntity>> =
        combine(_playlists, _searchQuery) { playlists, query ->
            val text = query.trim()
            if (text.isEmpty()) {
                emptyList()
            } else {
                playlists.filter { it.name.contains(text, ignoreCase = true) }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())


    private var playlistTracksJob: Job? = null


    /** How the queue repeats: off, all or one. Restored from the store, then persisted on change. */
    private val _repeatMode = MutableStateFlow(PlaybackController.REPEAT_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    /** Whether the queue plays shuffled. */
    private val _shuffleEnabled = MutableStateFlow(false)
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    // Built from the context rather than injected, so the view model's constructor stays what the
    // tests already build, and nothing opens the database until something asks for a correction.
    private val metadataOverrides: MetadataOverridesRepository by lazy {
        MetadataOverridesRepository(context)
    }
    private val metadataEnricher: MetadataEnricher by lazy {
        MetadataEnricher(context, TagReader(context), metadataOverrides)
    }

    private val albumEnricher: AlbumEnricher by lazy {
        AlbumEnricher(context, metadataOverrides)
    }
    private val artworkRepository: ArtworkRepository by lazy { ArtworkRepository(context) }

    // The bulk cover pass: what it has done so far, and the job that lets it be stopped.
    private val _coverFetch = MutableStateFlow<CoverFetchState?>(null)
    val coverFetch: StateFlow<CoverFetchState?> = _coverFetch.asStateFlow()
    private var coverFetchJob: Job? = null
    private val backupRepository: BackupRepository by lazy { BackupRepository(context) }
    private val playlistCoverStore: PlaylistCoverStore by lazy { PlaylistCoverStore(context) }
    private val replayGainReader: ReplayGainReader by lazy { ReplayGainReader(context) }

    private val loudnessMeter: LoudnessMeter by lazy { LoudnessMeter(context) }

    private val radioRepository: RadioStationRepository by lazy { RadioStationRepository(context) }

    private val bookmarkRepository: BookmarkRepository by lazy { BookmarkRepository(context) }

    private val customListRepository: CustomListRepository by lazy { CustomListRepository(context) }

    private val _customLists = MutableStateFlow<List<CustomLists.CustomList>>(emptyList())
    val customLists: StateFlow<List<CustomLists.CustomList>> = _customLists.asStateFlow()

    private val _customListMessage = MutableStateFlow<String?>(null)
    val customListMessage: StateFlow<String?> = _customListMessage.asStateFlow()

    private val _radioStations = MutableStateFlow<List<RadioStation>>(emptyList())
    val radioStations: StateFlow<List<RadioStation>> = _radioStations.asStateFlow()

    private val _bookmarks = MutableStateFlow<List<Bookmark>>(emptyList())
    val bookmarks: StateFlow<List<Bookmark>> = _bookmarks.asStateFlow()

    private val _extraMessage = MutableStateFlow<String?>(null)
    val extraMessage: StateFlow<String?> = _extraMessage.asStateFlow()

    fun dismissExtraMessage() {
        _extraMessage.value = null
    }

    fun loadRadioStations() {
        viewModelScope.launch {
            _radioStations.value = runCatching { radioRepository.all() }.getOrDefault(emptyList())
        }
    }

    /** Keeps a station, or says why the address cannot be one. */
    fun addRadioStation(name: String, url: String) {
        val station = RadioStationRules.create(name, url, java.util.UUID.randomUUID().toString())
        if (station == null) {
            _extraMessage.value =
                "That is not an address the player can open. A stream starts with http:// or https://."
            return
        }
        viewModelScope.launch {
            runCatching { radioRepository.save(station) }
            _radioStations.value = runCatching { radioRepository.all() }.getOrDefault(_radioStations.value)
            _extraMessage.value = "Added " + station.name + "."
        }
    }

    fun removeRadioStation(id: String) {
        viewModelScope.launch {
            runCatching { radioRepository.remove(id) }
            _radioStations.value = runCatching { radioRepository.all() }.getOrDefault(_radioStations.value)
        }
    }

    /**
     * Plays a stream the way a track plays: it becomes one item in the queue, so the notification,
     * the lock screen and the buttons act on it exactly as they do on a file.
     */
    fun playStream(station: RadioStation) {
        val stream = Track(
            id = station.id.hashCode().toLong(),
            title = station.name,
            artist = "Radio stream",
            album = "Radio",
            durationMs = 0,
            filePath = station.url
        )
        exoPlayer.loadQueue(listOf(stream), 0, autoPlay = true)
    }

    fun loadBookmarks() {
        viewModelScope.launch {
            _bookmarks.value = runCatching { bookmarkRepository.all() }.getOrDefault(emptyList())
        }
    }

    /** Keeps the place the player is at, unless it is the place already kept. */
    fun addBookmarkAtCurrentPosition(label: String) {
        val playing = exoPlayer.queue.value.getOrNull(exoPlayer.queueIndex.value)
        if (playing == null) {
            _extraMessage.value = "Nothing is playing, so there is no place to keep."
            return
        }
        val position = exoPlayer.positionMs.value
        if (Bookmarks.isSamePlace(_bookmarks.value, playing.filePath, position)) {
            _extraMessage.value = "There is already a bookmark at " + Bookmarks.timeLabel(position) + "."
            return
        }
        val bookmark = Bookmark(
            id = java.util.UUID.randomUUID().toString(),
            trackPath = playing.filePath,
            positionMs = position,
            label = label.trim(),
            createdAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            runCatching { bookmarkRepository.save(bookmark) }
            _bookmarks.value = runCatching { bookmarkRepository.all() }.getOrDefault(_bookmarks.value)
            _extraMessage.value = "Kept " + bookmark.displayLabel + " in " + playing.title + "."
        }
    }

    fun removeBookmark(id: String) {
        viewModelScope.launch {
            runCatching { bookmarkRepository.remove(id) }
            _bookmarks.value = runCatching { bookmarkRepository.all() }.getOrDefault(_bookmarks.value)
        }
    }

    /** Goes back to a kept place, in the track it belongs to. */
    fun jumpToBookmark(bookmark: Bookmark) {
        val playing = exoPlayer.queue.value.getOrNull(exoPlayer.queueIndex.value)
        if (playing != null && playing.filePath == bookmark.trackPath) {
            exoPlayer.seekTo(bookmark.positionMs)
            return
        }
        val library = _tracks.value.firstOrNull { it.filePath == bookmark.trackPath }
        if (library == null) {
            _extraMessage.value = "That track is not in the library any more."
            return
        }
        exoPlayer.loadQueue(listOf(library), 0, autoPlay = true)
        exoPlayer.seekTo(bookmark.positionMs)
    }

    private val loudnessRepository: LoudnessRepository by lazy { LoudnessRepository(context) }

    /** How far the loudness measurement has got, so the switch has something to show for itself. */
    data class LoudnessProgress(val done: Int, val total: Int, val measuring: Boolean)

    private val _loudnessProgress = MutableStateFlow(LoudnessProgress(0, 0, false))
    val loudnessProgress: StateFlow<LoudnessProgress> = _loudnessProgress.asStateFlow()

    private var loudnessJob: kotlinx.coroutines.Job? = null

    private val _crossfadeSeconds = MutableStateFlow(0)

    /** The fade between tracks in seconds. Off until he turns it on. */
    val crossfadeSeconds: StateFlow<Int> = _crossfadeSeconds.asStateFlow()

    private val _levelling = MutableStateFlow(false)

    /** Whether a track's own ReplayGain tags are applied. Off until he turns it on. */
    val levelling: StateFlow<Boolean> = _levelling.asStateFlow()

    /** The last track a gain was read for, so the tags are read once per track, not per tick. */
    private var lastGainTrackId = -1L

    /** The last track a play was counted for, so one listen is not counted twice. */
    private var lastCountedTrackId = -1L

    private val _backupMessage = MutableStateFlow<String?>(null)

    /** What the last backup or restore did, in words he can act on. */
    val backupMessage: StateFlow<String?> = _backupMessage.asStateFlow()

    private val _artworkPreviews = MutableStateFlow<List<ArtworkPreview>>(emptyList())

    /** The covers found for the album of the track on screen, already downloaded so they can be seen. */
    val artworkPreviews: StateFlow<List<ArtworkPreview>> = _artworkPreviews.asStateFlow()

    private val _findingArtwork = MutableStateFlow(false)
    val findingArtwork: StateFlow<Boolean> = _findingArtwork.asStateFlow()

    /**
     * What the last cover action did, or why it could not do it, tied to the track it happened on.
     *
     * Every cover action ends here: covers to look at, or one sentence saying what happened. An
     * action that starts and then says nothing is the bug he reported.
     */
    data class ArtworkNotice(val trackId: Long, val text: String)

    private val _artworkNotice = MutableStateFlow<ArtworkNotice?>(null)
    val artworkNotice: StateFlow<ArtworkNotice?> = _artworkNotice.asStateFlow()

    fun dismissArtworkNotice() {
        _artworkNotice.value = null
    }

    /** What the last naming action did, shown on the guessed-names screen. */
    private val _nameMessage = MutableStateFlow<String?>(null)
    val nameMessage: StateFlow<String?> = _nameMessage.asStateFlow()

    fun dismissNameMessage() {
        _nameMessage.value = null
    }

    /**
     * Keeps every guessed name as it stands, so it stops being a guess.
     *
     * Written as his own correction rather than as a tag: the file is not touched, and a later scan
     * shows his choice instead of working the same guess out again.
     */
    fun keepGuessedNames(tracks: List<Track>) {
        viewModelScope.launch {
            var written = 0
            for (track in tracks) {
                runCatching {
                    val stored = trackRepository.getTrackById(track.id) ?: return@runCatching
                    if (track.artistSource == TrackOverrideEntity.SOURCE_INFERRED &&
                        !LibraryNames.isMissing(track.artist)
                    ) {
                        metadataOverrides.put(
                            stored,
                            TrackOverrideEntity.FIELD_ARTIST,
                            track.artist,
                            TrackOverrideEntity.SOURCE_USER
                        )
                    }
                    if (track.albumSource == TrackOverrideEntity.SOURCE_INFERRED &&
                        !LibraryNames.isMissing(track.album)
                    ) {
                        metadataOverrides.put(
                            stored,
                            TrackOverrideEntity.FIELD_ALBUM,
                            track.album,
                            TrackOverrideEntity.SOURCE_USER
                        )
                    }
                    written++
                }
            }
            _nameMessage.value = if (written == 0) "Nothing to keep." else "Kept " + written + " names."
        }
    }

    /** Names a whole album in one go, which is the unit he thinks in. */
    fun correctGroup(tracks: List<Track>, artist: String, album: String) {
        viewModelScope.launch {
            var written = 0
            for (track in tracks) {
                runCatching {
                    val stored = trackRepository.getTrackById(track.id) ?: return@runCatching
                    if (!LibraryNames.isMissing(artist)) {
                        metadataOverrides.put(
                            stored,
                            TrackOverrideEntity.FIELD_ARTIST,
                            artist.trim(),
                            TrackOverrideEntity.SOURCE_USER
                        )
                    }
                    if (!LibraryNames.isMissing(album)) {
                        metadataOverrides.put(
                            stored,
                            TrackOverrideEntity.FIELD_ALBUM,
                            album.trim(),
                            TrackOverrideEntity.SOURCE_USER
                        )
                    }
                    written++
                }
            }
            _nameMessage.value = if (written == 0) "Nothing changed." else "Named " + written + " tracks."
        }
    }

    /** The track whose album a found cover belongs to. */
    private var artworkTrack: Track? = null

    /** How the visualiser card draws the tapped audio. */
    private val _visualizerStyle = MutableStateFlow(VisualizerStyle.BARS)
    val visualizerStyle: StateFlow<VisualizerStyle> = _visualizerStyle.asStateFlow()


    init {
        viewModelScope.launch {
            exoPlayer.playbackState.collect { state ->
                _playbackState.value = state
                // A play is counted the moment it starts, off the main thread, so nothing on the
                // playback path ever waits for the database.
                applyTrackGain(state)
                val id = PlayCounts.trackToCount(state, lastCountedTrackId)
                if (id != null) {
                    lastCountedTrackId = id
                    viewModelScope.launch(Dispatchers.IO) {
                        runCatching { trackRepository.recordPlay(id, System.currentTimeMillis()) }
                    }
                }
            }
        }
        viewModelScope.launch {
            // A context without a preferences file (a test double) simply keeps the defaults.
            runCatching {
                Triple(
                    SettingsDataStore.getRepeatModeFlow(context).first(),
                    SettingsDataStore.getShuffleFlow(context).first(),
                    SettingsDataStore.getVisualizerStyleFlow(context).first()
                )
            }.onSuccess { (storedRepeat, storedShuffle, storedStyle) ->
                applyRepeatMode(storedRepeat)
                applyShuffle(storedShuffle)
                _visualizerStyle.value = VisualizerStyle.fromName(storedStyle)
            }
        }
        loadTracks()
        viewModelScope.launch {
            runCatching { SettingsDataStore.getSortOrderFlow(context).first() }
                .onSuccess { stored -> _sortOrder.value = LibrarySort.Order.fromStored(stored) }
        }
        viewModelScope.launch {
            runCatching {
                val fade = SettingsDataStore.getCrossfadeSecondsFlow(context).first()
                val level = SettingsDataStore.getLevellingFlow(context).first()
                fade to level
            }.onSuccess { (fade, level) ->
                _crossfadeSeconds.value = fade
                _levelling.value = level
                exoPlayer.setCrossfadeSeconds(fade)
            }
        }
        rememberPosition()
        rememberQueue()
        restoreQueueOnce()
        viewModelScope.launch {
            playlistRepository.getAllPlaylists().collect { _playlists.value = it }
        }
        viewModelScope.launch {
            playlistRepository.getTrackCounts().collect { _playlistCounts.value = it }
        }
        viewModelScope.launch {
            SettingsDataStore.getShowAlbumArtFlow(context).collect { _showAlbumArt.value = it }
        }
    }


    /**
     * Fills the library, showing only the tracks inside the folders the user chose.
     *
     * Nothing is deleted here. A track outside the chosen folders stays in the database with its
     * favourite flag and its playlist entries, and comes back the moment the folders are cleared.
     */
    fun loadTracks() {
        viewModelScope.launch {
            _isLoading.value = true
            // If the chosen folders cannot be read - a context without a preferences file, a
            // broken profile - the library shows everything rather than nothing: a folder that
            // cannot be read must never look like an empty library.
            val foldersFlow = runCatching { MusicFolderStore.getFoldersFlow(context) }
                .getOrElse { flowOf(emptyList()) }
            // A context without a database (a test double) simply has no corrections.
            val correctionsFlow = runCatching { metadataOverrides.overrides() }
                .getOrElse { flowOf(emptyList()) }
            val artworkFlow = runCatching { artworkRepository.artwork() }
                .getOrElse { flowOf(emptyList()) }
            combine(
                trackRepository.getAllTracks(),
                foldersFlow,
                correctionsFlow,
                artworkFlow
            ) { stored, folders, corrections, artwork -> Library(stored, folders, corrections, artwork) }
                .collect { (stored, folders, corrections, artwork) ->
                    val covers = artwork
                        .filter { it.status == AlbumArtworkEntity.STATUS_CHOSEN }
                        .associate { it.albumKey to it.imagePath }
                    val scope = folders.mapNotNull { mediaStoreScanner.scopeOf(it) }
                    val visible = if (folders.isEmpty()) {
                        stored
                    } else {
                        stored.filter { FolderScope.contains(scope, it.volumeName, it.relativePath) }
                    }
                    _tracks.value = visible.map { entity ->
                        entity.toTrack(
                            corrections,
                            covers[ArtworkKey.albumKey(entity.artist, entity.album, entity.filePath)]
                        )
                    }
                    _isLoading.value = false
                }
        }
    }


    /** The result of the last scan, shown on the library screen. */
    private val _scanReport = MutableStateFlow<ScanReport?>(null)
    val scanReport: StateFlow<ScanReport?> = _scanReport.asStateFlow()

    /**
     * The tracks whose file the last scan did not see.
     *
     * Ids rather than rows: the library redraws itself from its own flows, so a track that comes
     * back stops being marked without anything being copied around here.
     */
    private val _unavailableIds = MutableStateFlow<Set<Long>>(emptySet())
    val unavailableIds: StateFlow<Set<Long>> = _unavailableIds.asStateFlow()

    private val _fileMessage = MutableStateFlow<String?>(null)

    /** What the last look for a missing file found, in words he can act on. */
    val fileMessage: StateFlow<String?> = _fileMessage.asStateFlow()

    fun dismissFileMessage() {
        _fileMessage.value = null
    }

    /** The folders the user chose to scan. An empty list means the whole device. */
    /**
     * The folders the user chose to scan, read when a screen asks for them rather than when the
     * view model is built: reading them opens a preferences file, which nothing should touch until
     * something is actually showing the list.
     */
    fun musicFolders(): Flow<List<String>> = MusicFolderStore.getFoldersFlow(context)

    /** Adds a folder the user picked, then scans so the choice has an effect right away. */
    fun addMusicFolder(treeUri: String) {
        viewModelScope.launch {
            MusicFolderStore.add(context, treeUri)
            scanLibrary()
        }
    }

    /**
     * Forgets a folder without touching the library. Removing the last one puts the app back on
     * whole-device scans; nothing is deleted here, and the next scan is the guarded one.
     */
    fun removeMusicFolder(treeUri: String) {
        viewModelScope.launch { MusicFolderStore.remove(context, treeUri) }
    }


    /**
     * Reads the device library - the whole device, or only the folders the user chose - and merges
     * it into what is stored.
     *
     * A scan over chosen folders never removes a track: rows the scan did not see may belong to a
     * folder whose permission lapsed, and that must not cost the user his library. A whole-device
     * scan may remove tracks that are gone, but only when it passes the size guard, and a refused
     * scan leaves everything exactly as it was and says so.
     */
    fun scanLibrary() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val folders = MusicFolderStore.getFoldersOnce(context)
                val result = if (folders.isEmpty()) {
                    mediaStoreScanner.scan()
                } else {
                    mediaStoreScanner.scanFolders(folders)
                }
                // A scan can change the library, so his playlists and favourites are written down
                // before it runs rather than after, when a bad scan has already cost him them.
                runCatching { backupRepository.backupNow() }
                val plan = trackRepository.mergeTracks(result.tracks, prune = folders.isEmpty())
                _scanReport.value = ScanReport.of(result, plan)
                refreshUnavailable(folders, result, plan)
                // Fill in the artists the scan could not find. The file's own tag is read first and
                // only a file with nothing to say gets a guess; both land as corrections, and the
                // library redraws itself through the corrections flow.
                viewModelScope.launch {
                    runCatching { metadataEnricher.enrich(result.tracks) }
                    // The album is filled after the artist, so a track whose artist the file name
                    // gave away and whose album did not is still named in one pass.
                    runCatching { albumEnricher.enrich(result.tracks) }
                }
            } catch (failure: Exception) {
                _scanReport.value = ScanReport(
                    scannedCount = 0,
                    added = 0,
                    updated = 0,
                    notFound = 0,
                    folders = emptyList(),
                    refused = true,
                    refusalReason = "The scan could not run, so your library was left alone.",
                    message = "The scan could not run, so your library was left alone."
                )
            } finally {
                _isLoading.value = false
            }
        }
    }


    /**
     * Marks the tracks the last scan did not see.
     *
     * Only when the scan could account for what it did not see. A refused scan, and a chosen folder
     * that could not be read, both leave rows out for reasons that have nothing to do with the
     * files, and a track wrongly marked "File not found" is worse than one marked late. The
     * whole-device scan is the exact case: nothing is outside it, so a row it did not see has no
     * file behind it.
     */
    private suspend fun refreshUnavailable(
        folders: List<String>,
        result: ScanResult,
        plan: MergePlan
    ) {
        if (plan.refused) return
        val scope = folders.mapNotNull { runCatching { mediaStoreScanner.scopeOf(it) }.getOrNull() }
        val unreadable = result.folders.any { it.state == FolderState.UNAVAILABLE }
        if (folders.isNotEmpty() && (unreadable || scope.size != folders.size)) return
        val stored = runCatching { trackRepository.getAllTracksOnce() }.getOrDefault(emptyList())
        val considered = if (folders.isEmpty()) {
            stored
        } else {
            stored.filter { FolderScope.contains(scope, it.volumeName, it.relativePath) }
        }
        val scannedPaths = result.tracks.map { it.filePath }.toSet()
        _unavailableIds.value = UnavailableTracks.missingFrom(
            considered.map {
                UnavailableTracks.Stored(it.id, it.filePath, it.title, it.artist, it.durationMs)
            },
            scannedPaths
        )
    }


    /**
     * Looks for the file of a track the scan did not see, and points the entry at it.
     *
     * The device is read the way a scan reads it, and the file is recognised by the app's one
     * re-find rule ([UnavailableTracks.locate]). Nothing is written when the file is not there: the
     * entry stays, marked, until he removes it himself.
     */
    fun locateTrack(track: Track) {
        viewModelScope.launch {
            val folders = runCatching { MusicFolderStore.getFoldersOnce(context) }
                .getOrDefault(emptyList())
            val found = runCatching {
                if (folders.isEmpty()) mediaStoreScanner.scan() else mediaStoreScanner.scanFolders(folders)
            }.getOrNull()
            if (found == null) {
                _fileMessage.value = "The device could not be read, so nothing was looked for."
                return@launch
            }
            // The stored row, not the corrected one: what is being matched is what the file says.
            val row = runCatching { trackRepository.getTrackById(track.id) }.getOrNull() ?: return@launch
            val wanted = UnavailableTracks.Stored(row.id, row.filePath, row.title, row.artist, row.durationMs)
            val onDevice = found.tracks.map {
                LibraryBackup.KnownTrack(it.filePath, it.title, it.durationMs)
            }
            val index = UnavailableTracks.locate(wanted, onDevice)
            if (index < 0) {
                _fileMessage.value = "Not found on this device. The entry stays until you remove it."
                return@launch
            }
            val match = found.tracks[index]
            if (match.filePath == row.filePath) {
                forgetUnavailable(row.id)
                _fileMessage.value = "Found it, back in its own place."
                return@launch
            }
            val already = runCatching { trackRepository.getAllTracksOnce() }.getOrDefault(emptyList())
                .firstOrNull { it.filePath == match.filePath && it.id != row.id }
            if (already == null) {
                runCatching {
                    trackRepository.repathTrack(
                        row.id,
                        match.filePath,
                        match.volumeName,
                        match.relativePath
                    )
                }
                forgetUnavailable(row.id)
                _fileMessage.value = "Found it at " + match.relativePath.ifBlank { "a new place" } +
                    ". The entry points there now, with its plays and its playlist places."
                return@launch
            }
            // The scan has already stored the moved file as its own row. Point this entry at that
            // row and carry across what it knows, rather than leaving two entries for one file.
            runCatching {
                trackRepository.carryOver(row.id, already.id)
                playlistRepository.moveTrackReferences(row.id, already.id)
                trackRepository.deleteTrack(row.id)
            }
            forgetUnavailable(row.id)
            _fileMessage.value = "Found it. This entry joined the one the scan had already found, " +
                "and its playlist places came with it."
        }
    }


    /**
     * The rows whose files are missing, so the library can show them before he decides.
     *
     * Read from the library the screen already has rather than from the database, so the list he
     * reviews is the list he is looking at.
     */
    val missingTracks: StateFlow<List<Track>> =
        combine(_tracks, _unavailableIds) { tracks, missing -> tracks.filter { it.id in missing } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())


    /**
     * Removes the rows whose files are not there, and only those.
     *
     * The one place in the app where a track row is deleted, and it happens on his tap after a
     * question that says what goes with it: playlist_track has a foreign key with cascade delete, so
     * a playlist entry that pointed at one of these goes too. No file of his is touched - there is
     * no file there to touch.
     */
    fun removeMissingTracks() {
        val missing = _unavailableIds.value
        if (missing.isEmpty()) return
        viewModelScope.launch {
            var removed = 0
            missing.forEach { id ->
                if (runCatching { trackRepository.deleteTrack(id) }.isSuccess) removed++
            }
            _unavailableIds.value = emptySet()
            _fileMessage.value = when (removed) {
                0 -> "Nothing was removed."
                1 -> "Removed 1 missing track, and any playlist entry that pointed at it."
                else -> "Removed " + removed + " missing tracks, and any playlist entry that " +
                    "pointed at them."
            }
        }
    }

    private fun forgetUnavailable(id: Long) {
        _unavailableIds.value = _unavailableIds.value - id
    }


    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }


    fun toggleFavouritesOnly() {
        _favouritesOnly.value = !_favouritesOnly.value
    }


    /** Flips the favourite flag in the database, which the library then re-reads. */
    fun toggleFavourite(track: Track) {
        viewModelScope.launch {
            trackRepository.setFavorite(track.id, !track.isFavorite)
        }
    }


    /**
     * Plays a track inside the list it was tapped in.
     *
     * The queue is what gives next and previous somewhere to go; a single loaded track has no
     * neighbours. Screens that show their own list pass it in so the queue matches what was tapped.
     */
    fun playTrack(track: Track, queue: List<Track> = visibleTracks.value) {
        val index = startIndexFor(queue, track)
        if (queue.size <= 1) {
            exoPlayer.loadTrack(track, autoPlay = true)
            return
        }
        exoPlayer.loadQueue(queue, index, autoPlay = true)
    }


    fun seekTo(positionMs: Long) {
        exoPlayer.seekTo(positionMs)
    }


    /** Changes the library order and remembers it, so the next launch opens the way he left it. */
    fun setSortOrder(order: LibrarySort.Order) {
        _sortOrder.value = order
        viewModelScope.launch {
            runCatching { SettingsDataStore.saveSortOrder(context, order.stored) }
        }
    }


    /**
     * Writes the queue down whenever the player's queue changes, so what is restored is the queue
     * he actually has, including one he reordered or added to by hand. There is no second copy to
     * drift: the player's queue is the queue.
     */
    private fun rememberQueue() {
        viewModelScope.launch {
            // A player double may hand back no queue at all; then there is nothing to write down.
            val queueFlow: StateFlow<List<Track>>? = exoPlayer.queue
            val indexFlow: StateFlow<Int>? = exoPlayer.queueIndex
            if (queueFlow == null || indexFlow == null) return@launch
            combine(queueFlow, indexFlow) { queue, index -> queue to index }
                .collect { (queue, index) ->
                    if (queue.isNotEmpty()) {
                        runCatching {
                            SettingsDataStore.saveQueue(context, queue.map { it.filePath }, index)
                        }
                    }
                }
        }
    }


    /**
     * Applies the current track's ReplayGain, reading the tags once when the track changes.
     *
     * With levelling off the gain is reset to 1, so turning it off takes effect on the track
     * playing rather than the next one.
     */
    private fun applyTrackGain(state: PlaybackState) {
        val playing = state as? PlaybackState.Playing ?: return
        if (playing.track.id == lastGainTrackId) return
        lastGainTrackId = playing.track.id
        if (!_levelling.value) {
            exoPlayer.setGain(1f)
            return
        }
        val path = playing.track.filePath
        viewModelScope.launch {
            // The file's own ReplayGain wins when it carries one. A file that carries none falls back
            // to what the app measured itself, which is the case for almost all of his library.
            val fromTag = runCatching { replayGainReader.gainFor(path) }.getOrDefault(1f)
            val gain = if (fromTag != 1f) {
                fromTag
            } else {
                val measured = runCatching { loudnessRepository.forPath(path) }.getOrNull()
                if (measured == null) 1f else Loudness.gainFor(measured.lufs)
            }
            exoPlayer.setGain(gain)
        }
    }

    /**
     * Measures the tracks that have never been measured, one at a time.
     *
     * Runs in the app, not in a tag: a track is measured once and remembered, so a second run only
     * touches what is new. The window it decodes is a few seconds from the middle of each track, so
     * a library of a few hundred takes minutes rather than hours, and nothing is written to his
     * audio files.
     */
    fun measureLoudness(tracks: List<Track>) {
        if (loudnessJob?.isActive == true) return
        loudnessJob = viewModelScope.launch {
            val measured = runCatching { loudnessRepository.all() }.getOrDefault(emptyMap())
            val remaining = tracks.filter { it.filePath !in measured }
            var done = tracks.size - remaining.size
            _loudnessProgress.value = LoudnessProgress(done, tracks.size, true)
            for (track in remaining) {
                val lufs = runCatching { loudnessMeter.measure(track.filePath) }
                    .getOrDefault(Double.NEGATIVE_INFINITY)
                if (lufs.isFinite() && lufs > Loudness.SILENCE_LUFS) {
                    runCatching { loudnessRepository.save(track.filePath, lufs) }
                }
                done++
                _loudnessProgress.value = LoudnessProgress(done, tracks.size, true)
            }
            _loudnessProgress.value = LoudnessProgress(done, tracks.size, false)
            // The track playing now may be one of the ones just measured.
            lastGainTrackId = -1L
            applyTrackGain(_playbackState.value)
        }
    }

    /** Stops measuring where it got to; everything already measured is kept. */
    fun cancelLoudnessMeasurement() {
        loudnessJob?.cancel()
        loudnessJob = null
        _loudnessProgress.value = _loudnessProgress.value.copy(measuring = false)
    }


    /** Sets the fade between tracks and remembers it. */
    fun setCrossfadeSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(0, 15)
        _crossfadeSeconds.value = clamped
        exoPlayer.setCrossfadeSeconds(clamped)
        viewModelScope.launch {
            runCatching { SettingsDataStore.saveCrossfadeSeconds(context, clamped) }
        }
    }


    /** Turns ReplayGain levelling on or off and remembers it. */
    fun setLevelling(enabled: Boolean) {
        _levelling.value = enabled
        lastGainTrackId = -1L
        viewModelScope.launch {
            runCatching { SettingsDataStore.saveLevelling(context, enabled) }
        }
        applyTrackGain(_playbackState.value)
    }


    /** The tracks he played most recently, newest first. */
    fun recentlyPlayed(): Flow<List<Track>> = historyFlow { trackRepository.getRecentlyPlayed() }

    /** The tracks he has played the most. */
    fun mostPlayed(): Flow<List<Track>> = historyFlow { trackRepository.getMostPlayed() }

    /** Forgets the play history, leaving the tracks themselves untouched. */
    fun clearPlayHistory() {
        lastCountedTrackId = -1L
        viewModelScope.launch { runCatching { trackRepository.clearPlayHistory() } }
    }

    private fun historyFlow(source: () -> Flow<List<TrackEntity>>): Flow<List<Track>> = flow {
        val rows = runCatching { source().first() }.getOrDefault(emptyList())
        emit(rows.map { it.toTrack() })
    }


    private val _playlistMessage = MutableStateFlow<String?>(null)

    /** What the last add-to-playlist did, in words he can act on. */
    val playlistMessage: StateFlow<String?> = _playlistMessage.asStateFlow()


    /**
     * Adds a track to a playlist he already has.
     *
     * If the playlist already holds it, nothing is added and the message says so: a duplicate in a
     * playlist is a mistake he would only notice much later.
     */
    fun addToPlaylist(track: Track, playlistId: Long) {
        viewModelScope.launch {
            val playlist = runCatching { playlistRepository.getPlaylistById(playlistId) }.getOrNull()
            val name = playlist?.name ?: "the playlist"
            val refs = runCatching { playlistRepository.getPlaylistTrackRefs(playlistId) }
                .getOrDefault(emptyList())
            val outcome = PlaylistAdd.outcome(refs.any { it.trackId == track.id })
            if (outcome == PlaylistAdd.Outcome.ADDED) {
                runCatching {
                    playlistRepository.insertPlaylistTrack(
                        PlaylistTrackCrossRef(
                            playlistId = playlistId,
                            trackId = track.id,
                            position = PlaylistAdd.nextPosition(refs.map { it.position })
                        )
                    )
                }
            }
            _playlistMessage.value = PlaylistAdd.message(outcome, name)
        }
    }


    /**
     * Puts several tracks into a playlist in one pass, in the order they were picked, and skips the
     * ones already there instead of adding them twice.
     */
    fun addTracksToPlaylist(tracks: List<Track>, playlistId: Long) {
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            val playlist = runCatching { playlistRepository.getPlaylistById(playlistId) }.getOrNull()
            val name = playlist?.name ?: "the playlist"
            val outcome = fillPlaylist(playlistId, tracks)
            _playlistMessage.value = BatchAdd.message(outcome.added, outcome.skipped, name)
        }
    }

    /** Creates a playlist named here and puts every picked track in it. */
    fun createPlaylistAndAddAll(name: String, tracks: List<Track>) {
        val wanted = name.trim()
        if (wanted.isEmpty()) {
            _playlistMessage.value = "A playlist needs a name"
            return
        }
        if (tracks.isEmpty()) {
            _playlistMessage.value = "Nothing is selected"
            return
        }
        viewModelScope.launch {
            val taken = _playlists.value.map { it.name }.toSet()
            val finalName = LibraryBackup.freeName(wanted, taken)
            val id = runCatching {
                playlistRepository.insertPlaylist(
                    PlaylistEntity(
                        name = finalName,
                        coverArtUri = null,
                        createdAt = System.currentTimeMillis()
                    )
                )
            }.getOrNull() ?: return@launch
            val outcome = fillPlaylist(id, tracks)
            _playlistMessage.value = BatchAdd.message(outcome.added, outcome.skipped, finalName)
        }
    }

    /** Adds what is missing, keeps the order, and reports both counts. */
    private suspend fun fillPlaylist(playlistId: Long, tracks: List<Track>): BatchAdd.Outcome {
        val refs = runCatching { playlistRepository.getPlaylistTrackRefs(playlistId) }
            .getOrDefault(emptyList())
        val present = refs.map { it.trackId }.toMutableSet()
        val positions = refs.map { it.position }.toMutableList()
        var added = 0
        var skipped = 0
        tracks.forEach { track ->
            if (!present.add(track.id)) {
                skipped++
                return@forEach
            }
            val position = PlaylistAdd.nextPosition(positions)
            val stored = runCatching {
                playlistRepository.insertPlaylistTrack(
                    PlaylistTrackCrossRef(
                        playlistId = playlistId,
                        trackId = track.id,
                        position = position
                    )
                )
            }.isSuccess
            if (stored) {
                positions.add(position)
                added++
            } else {
                present.remove(track.id)
                skipped++
            }
        }
        return BatchAdd.Outcome(added, skipped)
    }

    /** Creates a playlist named here and puts the track in it. */
    fun createPlaylistAndAdd(name: String, track: Track) {
        val wanted = name.trim()
        if (wanted.isEmpty()) {
            _playlistMessage.value = "A playlist needs a name"
            return
        }
        viewModelScope.launch {
            val taken = _playlists.value.map { it.name }.toSet()
            val finalName = LibraryBackup.freeName(wanted, taken)
            val id = runCatching {
                playlistRepository.insertPlaylist(
                    PlaylistEntity(
                        name = finalName,
                        coverArtUri = null,
                        createdAt = System.currentTimeMillis()
                    )
                )
            }.getOrNull() ?: return@launch
            runCatching {
                playlistRepository.insertPlaylistTrack(
                    PlaylistTrackCrossRef(playlistId = id, trackId = track.id, position = 0)
                )
            }
            _playlistMessage.value = PlaylistAdd.message(PlaylistAdd.Outcome.ADDED, finalName)
        }
    }


    fun dismissPlaylistMessage() {
        _playlistMessage.value = null
    }


    /**
     * Changes the speed for this session only.
     *
     * Deliberately not saved: opening the app at 0.8 speed because of something set days ago is
     * exactly the surprise this avoids.
     */
    fun setSpeed(speed: Float) {
        exoPlayer.setSpeed(PlaybackSpeed.clamp(speed))
    }


    /** Puts a track straight after the one playing. */
    fun playNext(track: Track) {
        exoPlayer.playNext(track)
    }


    /** Drops one item from the queue. */
    fun removeFromQueue(index: Int) {
        exoPlayer.removeFromQueue(index)
    }


    /** Moves one item of the queue. */
    fun moveInQueue(from: Int, to: Int) {
        exoPlayer.moveInQueue(from, to)
    }


    /**
     * Empties the queue.
     *
     * Playback stops first, so emptying does not make the player run down the queue on its way
     * out. The entries are then removed from the end, which never shifts the index of what is
     * left, and the last removal takes the playing track with it. Nothing is deleted from his
     * library: a queue is what is lined up, not what he owns.
     */
    fun clearQueue() {
        exoPlayer.pause()
        for (index in queue.value.indices.reversed()) {
            exoPlayer.removeFromQueue(index)
        }
    }


    /**
     * Remembers where in the track he is, so a resume lands in the same place rather than at the
     * start. Driven by the player's own position updates, saved about every ten seconds, so it
     * costs one write per ten seconds of listening rather than a timer of its own.
     */
    private fun rememberPosition() {
        viewModelScope.launch {
            // A player double can hand back no position flow at all; then there is nothing to save.
            val positions: StateFlow<Long>? = exoPlayer.positionMs
            if (positions == null) return@launch
            var ticks = 0
            positions.collect { position ->
                ticks++
                if (position > 0L && ticks % POSITION_SAVE_TICKS == 0) {
                    runCatching { SettingsDataStore.saveLastPosition(context, position) }
                }
            }
        }
    }


    /**
     * Brings the queue back exactly where it was, and stays paused.
     *
     * Nothing starts playing on its own: the queue is loaded with playback off and the position is
     * put back, so pressing play continues the album instead of starting it. A track that is no
     * longer in the library is skipped rather than failing the whole restore.
     */
    private fun restoreQueueOnce() {
        viewModelScope.launch {
            val paths = runCatching { SettingsDataStore.getQueuePathsFlow(context).first() }
                .getOrDefault(emptyList())
            if (paths.isEmpty()) return@launch
            val index = runCatching { SettingsDataStore.getQueueIndexFlow(context).first() }
                .getOrDefault(0)
            val position = runCatching { SettingsDataStore.getLastPositionFlow(context).first() }
                .getOrDefault(0L)
            // The library arrives after this runs, so wait for it, but not forever.
            val library = withTimeoutOrNull(8_000) { _tracks.first { it.isNotEmpty() } } ?: return@launch
            val byPath = library.associateBy { it.filePath }
            val restored = paths.mapNotNull { byPath[it] }
            if (restored.isEmpty()) return@launch
            val playingPath = paths.getOrNull(index)
            val startIndex = restored.indexOfFirst { it.filePath == playingPath }.coerceAtLeast(0)
            exoPlayer.loadQueue(restored, startIndex, autoPlay = false)
            if (position > 0L) exoPlayer.seekTo(position)
        }
    }


    /** What shuffle keeps together: single tracks, albums or artists. */
    private val _shuffleMode = MutableStateFlow(
        runCatching {
            SmartShuffle.Mode.of(
                context.getSharedPreferences(PREFERENCES, android.content.Context.MODE_PRIVATE)
                    .getString(KEY_SHUFFLE_MODE, null)
            )
        }.getOrDefault(SmartShuffle.Mode.OFF)
    )

    val shuffleMode: StateFlow<SmartShuffle.Mode> = _shuffleMode.asStateFlow()

    /** Chooses what shuffle keeps together, and reshuffles straight away if shuffle is on. */
    fun setShuffleMode(mode: SmartShuffle.Mode) {
        _shuffleMode.value = mode
        runCatching {
            context.getSharedPreferences(PREFERENCES, android.content.Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SHUFFLE_MODE, mode.id)
                .apply()
        }
        if (_shuffleEnabled.value) {
            queueBeforeShuffle = queueBeforeShuffle ?: exoPlayer.queue.value
            applyShuffle(true)
        }
    }

    /** Cycles repeat: off, all, one, off. */
    fun cycleRepeatMode() {
        val next = PlaybackOptions.nextRepeatMode(_repeatMode.value)
        applyRepeatMode(next)
        viewModelScope.launch {
            runCatching { SettingsDataStore.saveRepeatMode(context, next) }
        }
    }


    /** Turns shuffle on or off. The current track keeps playing either way. */
    fun toggleShuffle() {
        val next = !_shuffleEnabled.value
        applyShuffle(next)
        viewModelScope.launch {
            runCatching { SettingsDataStore.saveShuffle(context, next) }
        }
    }


    /** Remembers the visualiser style and applies it straight away. */
    fun setVisualizerStyle(style: VisualizerStyle) {
        _visualizerStyle.value = style
        viewModelScope.launch {
            runCatching { SettingsDataStore.saveVisualizerStyle(context, style.name) }
        }
    }


    private fun applyRepeatMode(mode: Int) {
        _repeatMode.value = mode
        exoPlayer.setRepeatMode(mode)
    }


    /**
     * Shuffle that keeps an album or an artist together.
     *
     * The order is worked out here and handed to the player as an ordinary queue, so what plays is
     * exactly what the queue shows and next and previous still move through it in order. The
     * player's own shuffle stays off for that reason.
     */
    private fun applyShuffle(enabled: Boolean) {
        _shuffleEnabled.value = enabled
        val current = exoPlayer.queue.value
        val playing = exoPlayer.queue.value.getOrNull(exoPlayer.queueIndex.value)
        val position = exoPlayer.positionMs.value
        val wasPlaying = _playbackState.value is PlaybackState.Playing
        if (!enabled) {
            val original = queueBeforeShuffle
            queueBeforeShuffle = null
            exoPlayer.setShuffleModeEnabled(false)
            if (original != null && original.isNotEmpty()) {
                val index = original.indexOfFirst { it.id == playing?.id }.coerceAtLeast(0)
                exoPlayer.loadQueue(original, index, autoPlay = wasPlaying)
                if (position > 0L) exoPlayer.seekTo(position)
            }
            return
        }
        if (current.isEmpty()) {
            exoPlayer.setShuffleModeEnabled(false)
            return
        }
        if (queueBeforeShuffle == null) queueBeforeShuffle = current
        val ordered = SmartShuffle.order(current, _shuffleMode.value, startWith = playing)
        val index = ordered.indexOfFirst { it.id == playing?.id }.coerceAtLeast(0)
        exoPlayer.setShuffleModeEnabled(false)
        exoPlayer.loadQueue(ordered, index, autoPlay = wasPlaying)
        if (position > 0L) exoPlayer.seekTo(position)
    }

    /** The order the queue had before a shuffle, so turning it off puts his order back. */
    private var queueBeforeShuffle: List<Track>? = null


    fun seekToNext() {
        exoPlayer.seekToNext()
    }


    fun seekToPrevious() {
        exoPlayer.seekToPrevious()
    }


    /** Creates a playlist from the name typed in the playlists screen. */
    fun createPlaylist(name: String, emoji: String = PlaylistEmoji.DEFAULT) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            playlistRepository.insertPlaylist(
                PlaylistEntity(
                    name = trimmed,
                    coverArtUri = null,
                    createdAt = System.currentTimeMillis(),
                    emoji = emoji
                )
            )
        }
    }


    /** Watches the tracks of one playlist, so the detail screen follows changes. */
    fun loadPlaylist(playlistId: Long) {
        playlistTracksJob?.cancel()
        playlistTracksJob = viewModelScope.launch {
            playlistRepository.getTracksForPlaylist(playlistId).collect { entities ->
                _playlistTracks.value = entities.map { it.toTrack() }
            }
        }
    }


    fun addTrackToPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            val position = _playlistTracks.value.size
            playlistRepository.insertPlaylistTrack(
                PlaylistTrackCrossRef(playlistId = playlistId, trackId = track.id, position = position)
            )
        }
    }


    /**
     * Copies the picture he picked into the app's own files and makes it the playlist's cover.
     *
     * The copy is the point: the picker's permission lasts one moment, so a cover that stayed a
     * reference would vanish after a restart. His music is never touched - the copy lives in the
     * app's files, not beside the tracks.
     */
    fun setPlaylistCover(playlistId: Long, source: android.net.Uri) {
        viewModelScope.launch {
            val playlist = runCatching { playlistRepository.getPlaylistById(playlistId) }.getOrNull()
                ?: return@launch
            val path = playlistCoverStore.copy(playlistId, source)
            if (path == null) {
                _playlistMessage.value = "That picture could not be read, so the cover is unchanged. " +
                    "Only a picture up to " + (PlaylistCoverStore.MAX_BYTES / (1024 * 1024)) + " MB can be used."
                return@launch
            }
            playlistRepository.updatePlaylist(playlistId, playlist.name, path)
        }
    }

    /**
     * Writes a playlist as a plain .m3u where he chose to put it.
     *
     * The file holds paths, not music: nothing is copied, and nothing is written into his music
     * folders - the destination is his, picked in the system save dialog.
     */
    fun exportPlaylist(playlistId: Long, destination: android.net.Uri) {
        viewModelScope.launch {
            val tracks = runCatching { playlistRepository.getTracksForPlaylist(playlistId).first() }
                .getOrDefault(emptyList())
            val text = M3uPlaylist.export(tracks.map { it.filePath })
            val written = runCatching {
                context.contentResolver.openOutputStream(destination)?.use { output ->
                    output.write(text.toByteArray())
                    true
                } ?: false
            }.getOrDefault(false)
            _playlistMessage.value = when {
                !written -> "The playlist could not be written there."
                tracks.isEmpty() -> "The playlist is empty, so the file holds no tracks."
                tracks.size == 1 -> "Wrote 1 track into the playlist file."
                else -> "Wrote " + tracks.size + " tracks into the playlist file."
            }
        }
    }


    /**
     * Reads a .m3u he picked and makes a new playlist from it.
     *
     * Every line is matched against the library with the app's one re-find rule, and the new
     * playlist takes a free name, so an import never overwrites one he already has. Lines that match
     * nothing are counted and said out loud rather than dropped in silence.
     */
    fun importPlaylist(source: android.net.Uri) {
        viewModelScope.launch {
            // A picked file is not necessarily a playlist: it can be a video, an album of photos,
            // or something enormous. Only a text file up to a sane size is read into memory.
            val text = runCatching {
                context.contentResolver.openInputStream(source)?.use { input ->
                    val buffer = ByteArray(MAX_M3U_BYTES)
                    var read = 0
                    while (read < buffer.size) {
                        val count = input.read(buffer, read, buffer.size - read)
                        if (count <= 0) break
                        read += count
                    }
                    if (input.read() != -1) null else String(buffer, 0, read)
                }
            }.getOrNull()
            if (text == null) {
                _playlistMessage.value = "That file could not be read as a playlist. Only a .m3u text " +
                    "file up to " + (MAX_M3U_BYTES / (1024 * 1024)) + " MB can be imported."
                return@launch
            }
            val lines = M3uPlaylist.parse(text)
            if (lines.isEmpty()) {
                _playlistMessage.value = "That file holds no tracks."
                return@launch
            }
            val stored = runCatching { trackRepository.getAllTracksOnce() }.getOrDefault(emptyList())
            val known = stored.map { LibraryBackup.KnownTrack(it.filePath, it.title, it.durationMs) }
            val matched = mutableListOf<Long>()
            val byFileName = stored
                .mapIndexed { index, track -> M3uPlaylist.fileNameOf(track.filePath) to index }
                .groupBy({ it.first.lowercase() }, { it.second })
            lines.forEach { line ->
                val ref = LibraryBackup.TrackRef(path = line, title = "", artist = "", durationMs = 0)
                val exact = LibraryBackup.matchIndex(ref, known)
                // A file written on a computer names a drive the phone does not have, so the full
                // path matches nothing; the name at the end is what survives that, and it is only
                // used when exactly one track carries it.
                val index = if (exact >= 0) {
                    exact
                } else {
                    val candidates = byFileName[M3uPlaylist.fileNameOf(line).lowercase()].orEmpty()
                    if (candidates.size == 1) candidates.first() else -1
                }
                if (index >= 0 && stored[index].id !in matched) matched.add(stored[index].id)
            }
            if (matched.isEmpty()) {
                _playlistMessage.value = "None of the " + lines.size + " track" +
                    (if (lines.size == 1) "" else "s") + " in that file are in your library."
                return@launch
            }
            val taken = _playlists.value.map { it.name }.toSet()
            val name = LibraryBackup.freeName(M3uPlaylist.nameFrom(displayNameOf(source)), taken)
            val playlistId = runCatching {
                playlistRepository.insertPlaylist(
                    PlaylistEntity(name = name, coverArtUri = null, createdAt = System.currentTimeMillis())
                )
            }.getOrNull() ?: return@launch
            matched.forEachIndexed { position, id ->
                runCatching {
                    playlistRepository.insertPlaylistTrack(
                        PlaylistTrackCrossRef(playlistId = playlistId, trackId = id, position = position)
                    )
                }
            }
            val missing = lines.size - matched.size
            _playlistMessage.value = buildString {
                append("Made " + name + " with " + matched.size + " track")
                if (matched.size != 1) append("s")
                if (missing > 0) {
                    append(". " + missing + " line" + (if (missing == 1) "" else "s") +
                        " matched nothing in your library.")
                } else {
                    append(".")
                }
            }
        }
    }

    /** The name the picked file calls itself, for naming the playlist after it. */
    private fun displayNameOf(uri: android.net.Uri): String = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    }.getOrNull() ?: uri.lastPathSegment.orEmpty()


    /** Drops the playlist's cover, back to the app's own placeholder. */
    fun clearPlaylistCover(playlistId: Long) {
        viewModelScope.launch {
            val playlist = runCatching { playlistRepository.getPlaylistById(playlistId) }.getOrNull()
                ?: return@launch
            playlistCoverStore.delete(playlistId)
            playlistRepository.updatePlaylist(playlistId, playlist.name, null)
        }
    }


    /** Renames a playlist, keeping the cover art it already has. */
    fun renamePlaylist(playlistId: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val existing = playlistRepository.getPlaylistById(playlistId)
            playlistRepository.updatePlaylist(playlistId, trimmed, existing?.coverArtUri)
        }
    }


    /** Takes one track out of a playlist and renumbers the rest so positions stay contiguous. */
    fun removeTrackFromPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            playlistRepository.removeTrackFromPlaylist(playlistId, track.id)
            resequencePlaylist(playlistId)
        }
    }


    /** Moves a track one place up (offset -1) or down (offset +1) inside the playlist. */
    fun moveTrackInPlaylist(playlistId: Long, track: Track, offset: Int) {
        if (offset == 0) return
        viewModelScope.launch {
            val refs = playlistRepository.getPlaylistTrackRefs(playlistId).sortedBy { it.position }
            val from = refs.indexOfFirst { it.trackId == track.id }
            if (from == -1) return@launch
            val to = (from + offset).coerceIn(0, refs.size - 1)
            if (to == from) return@launch
            val reordered = refs.toMutableList()
            val moving = reordered.removeAt(from)
            reordered.add(to, moving)
            reordered.forEachIndexed { position, ref ->
                playlistRepository.updateTrackPosition(playlistId, ref.trackId, position)
            }
        }
    }


    private suspend fun resequencePlaylist(playlistId: Long) {
        playlistRepository.getPlaylistTrackRefs(playlistId)
            .sortedBy { it.position }
            .forEachIndexed { position, ref ->
                playlistRepository.updateTrackPosition(playlistId, ref.trackId, position)
            }
    }


    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { playlistRepository.deletePlaylist(playlistId) }
    }


    private fun TrackEntity.toTrack(
        corrections: List<TrackOverrideEntity> = emptyList(),
        coverPath: String? = null
    ): Track {
        val resolved = MetadataOverrides.resolve(
            overrides = corrections,
            path = filePath,
            documentId = metadataOverrides.documentIdOf(filePath),
            title = title,
            artist = artist,
            durationMs = durationMs
        )
        val correctedArtist = resolved[TrackOverrideEntity.FIELD_ARTIST]
        val correctedTitle = resolved[TrackOverrideEntity.FIELD_TITLE]
        val correctedAlbum = resolved[TrackOverrideEntity.FIELD_ALBUM]
        return Track(
            id = id,
            title = correctedTitle?.value ?: title,
            artist = correctedArtist?.value ?: artist,
            album = correctedAlbum?.value ?: album,
            durationMs = durationMs,
            filePath = filePath,
            albumArtUri = coverPath ?: albumArtUri,
            appCoverPath = coverPath,
            genre = genre,
            dateAdded = dateAdded,
            isFavorite = isFavorite,
            rating = rating,
            relativePath = relativePath,
            artistSource = correctedArtist?.source,
            titleSource = correctedTitle?.source,
            albumSource = correctedAlbum?.source
        )
    }


    /**
     * Looks for a cover for every album that has none, one album at a time, in the background.
     *
     * The first cover the two sources offer for an album is kept, which is the same "best match"
     * order the single-album search uses, so a bulk pass and a hand search agree. It runs while he
     * keeps using the app and it can be stopped; what it kept stays either way.
     */
    fun fetchMissingCovers() {
        if (coverFetchJob?.isActive == true) return
        coverFetchJob = viewModelScope.launch {
            val albums = runCatching {
                LibraryBrowse.albums(_tracks.value).map {
                    CoverFetch.Album(
                        key = it.key,
                        artist = it.artist,
                        album = it.album,
                        hasCover = it.coverUri != null
                    )
                }
            }.getOrDefault(emptyList())
            val missing = CoverFetch.missing(albums)
            if (missing.isEmpty()) {
                _coverFetch.value = CoverFetchState(0, 0, 0, true, CoverFetch.summary(0, 0, false))
                return@launch
            }
            _coverFetch.value = CoverFetchState(0, missing.size, 0, false, null)
            var kept = 0
            var done = 0
            // Stopping cancels this coroutine, which ends the loop at the next wait rather than
            // needing a flag of its own.
            for (album in missing) {
                val lookup = runCatching {
                    artworkRepository.suggestions(
                        album.artist.ifBlank { null },
                        album.album.ifBlank { null },
                        album.key
                    )
                }.getOrNull()
                val best = lookup?.candidates?.firstOrNull()
                if (best != null) {
                    val saved = runCatching {
                        artworkRepository.choose(album.key, best, album.artist, album.album)
                    }.getOrNull()
                    if (saved != null) kept++
                }
                done++
                _coverFetch.value = CoverFetchState(done, missing.size, kept, false, null)
                // Two sources per album, so the pass waits a moment between them rather than
                // firing a hundred requests as fast as the loop can go.
                delay(120)
            }
            _coverFetch.value = CoverFetchState(
                done = done,
                total = missing.size,
                kept = kept,
                finished = true,
                message = CoverFetch.summary(kept, done, stopped = done < missing.size)
            )
        }
    }

    /** Stops the bulk cover pass where it is. Covers already kept stay. */
    fun stopCoverFetch() {
        coverFetchJob?.cancel()
        val state = _coverFetch.value
        if (state != null && !state.finished) {
            _coverFetch.value = state.copy(
                finished = true,
                message = CoverFetch.summary(state.kept, state.done, stopped = true)
            )
        }
    }

    /**
     * Keeps his rating for one track.
     *
     * The list is updated in place as well as the row, so the stars change where he is looking
     * without waiting for a rescan, and the database is the copy that survives a restart.
     */
    fun setRating(track: Track, stars: Int) {
        val clamped = stars.coerceIn(0, 5)
        viewModelScope.launch {
            runCatching { trackRepository.setRating(track.id, clamped) }
            _tracks.value = _tracks.value.map {
                if (it.id == track.id) it.copy(rating = clamped) else it
            }
        }
    }

    private val _duplicateGroups = MutableStateFlow<List<Duplicates.Group>>(emptyList())
    val duplicateGroups: StateFlow<List<Duplicates.Group>> = _duplicateGroups.asStateFlow()

    private val _duplicateMessage = MutableStateFlow<String?>(null)
    val duplicateMessage: StateFlow<String?> = _duplicateMessage.asStateFlow()

    fun dismissDuplicateMessage() {
        _duplicateMessage.value = null
    }

    /** Works out the groups from the library already in memory. Nothing is written. */
    fun loadDuplicates() {
        _duplicateGroups.value = Duplicates.groups(_tracks.value)
    }

    /**
     * Takes one copy out of the library.
     *
     * The row goes and the playlist entries with it; the file is never touched, so a rescan finds
     * it again. This only runs after he confirmed that one copy on the screen.
     */
    fun removeDuplicateFromLibrary(track: Track) {
        viewModelScope.launch {
            val removed = runCatching { trackRepository.deleteTrack(track.id) }.isSuccess
            if (removed) {
                _tracks.value = _tracks.value.filterNot { it.id == track.id }
                _duplicateMessage.value =
                    "Took " + track.title + " out of the library. The file is still on your phone."
                loadDuplicates()
            } else {
                _duplicateMessage.value = "That copy could not be removed. Nothing changed."
            }
        }
    }

    fun dismissCustomListMessage() {
        _customListMessage.value = null
    }

    fun loadCustomLists() {
        viewModelScope.launch {
            _customLists.value = runCatching { customListRepository.all() }.getOrDefault(emptyList())
        }
    }

    /**
     * Saves a list he built.
     *
     * The rules are checked first and the reason is said rather than saving a list that would never
     * hold anything. Nothing about his tracks is written: a list only says how to read them.
     */
    fun saveCustomList(name: String, rules: List<CustomLists.Rule>, matchAll: Boolean) {
        val problem = CustomLists.problem(name, rules)
        if (problem != null) {
            _customListMessage.value = problem
            return
        }
        viewModelScope.launch {
            val list = CustomLists.CustomList(
                id = java.util.UUID.randomUUID().toString(),
                name = name.trim(),
                rules = rules,
                matchAll = matchAll
            )
            val saved = runCatching { customListRepository.save(list) }.isSuccess
            _customLists.value =
                runCatching { customListRepository.all() }.getOrDefault(_customLists.value)
            _customListMessage.value = if (saved) {
                "Saved " + list.name + "."
            } else {
                "That list could not be saved."
            }
        }
    }

    /** Drops a list. The tracks it held are untouched, because it never held any. */
    fun deleteCustomList(id: String) {
        viewModelScope.launch {
            runCatching { customListRepository.remove(id) }
            _customLists.value =
                runCatching { customListRepository.all() }.getOrDefault(_customLists.value)
        }
    }

    /** Keeps a suggested artist as it stands, so it stops being a suggestion. */
    fun keepSuggestedArtist(track: Track) {
        writeArtist(track, track.artist)
    }


    /** Replaces a suggested artist with what he typed. */
    fun correctArtist(track: Track, artist: String) {
        val trimmed = artist.trim()
        if (trimmed.isEmpty()) return
        writeArtist(track, trimmed)
    }


    /**
     * Looks for covers of this track's album and downloads them so they can be seen.
     *
     * A file with no album tag is searched by its folder name, and whatever the search ends with -
     * covers, no covers, or sources that could not be reached - is said on the screen.
     */
    fun findArtwork(track: Track) {
        artworkTrack = track
        viewModelScope.launch {
            _findingArtwork.value = true
            _artworkPreviews.value = emptyList()
            _artworkNotice.value = null
            val query = CoverSearch.albumQuery(track.album, track.filePath)
            val key = ArtworkKey.albumKey(track.artist, track.album, track.filePath)
            val lookup = runCatching {
                artworkRepository.suggestions(track.artist, query.text.ifBlank { null }, key)
            }.getOrNull()
            val previews = (lookup?.candidates ?: emptyList()).take(4).mapNotNull { candidate ->
                val path = runCatching { artworkRepository.cache(candidate) }.getOrNull()
                if (path == null) null else ArtworkPreview(candidate, path)
            }
            _artworkPreviews.value = previews
            _findingArtwork.value = false
            val message = if (lookup == null) {
                "The cover search could not run. Check the connection and try again."
            } else {
                CoverSearch.outcomeMessage(
                    query = query,
                    reachedSources = lookup.reachedSources,
                    candidates = lookup.candidatesSeen,
                    downloaded = previews.size
                )
            }
            _artworkNotice.value = message?.let { ArtworkNotice(track.id, it) }
        }
    }

    /** Keeps one of the found covers for the whole album. */
    fun chooseArtwork(preview: ArtworkPreview) {
        val track = artworkTrack ?: return
        viewModelScope.launch {
            val key = ArtworkKey.albumKey(track.artist, track.album, track.filePath)
            val saved = runCatching {
                artworkRepository.choose(key, preview.candidate, track.artist, track.album)
            }.getOrNull()
            _artworkPreviews.value = emptyList()
            _artworkNotice.value = ArtworkNotice(
                track.id,
                if (saved == null) {
                    "The cover could not be saved. Check the connection and try again."
                } else {
                    "Cover kept for this album."
                }
            )
        }
    }

    /** Turns one cover down for this album, so it is not offered again. */
    fun rejectArtwork(preview: ArtworkPreview) {
        val track = artworkTrack ?: return
        viewModelScope.launch {
            val key = ArtworkKey.albumKey(track.artist, track.album, track.filePath)
            runCatching { artworkRepository.reject(key, preview.candidate, track.artist, track.album) }
            val left = _artworkPreviews.value.filter { it.candidate.id != preview.candidate.id }
            _artworkPreviews.value = left
            if (left.isEmpty()) {
                _artworkNotice.value = ArtworkNotice(
                    track.id,
                    "That was the last cover offered for this album. Find cover can look again."
                )
            }
        }
    }

    /**
     * Drops the cover the app chose, so the album shows whatever the file itself carries.
     *
     * A cover that came out of the file cannot be dropped: removing it would mean rewriting his
     * audio file, which this app does not do. That is said rather than leaving a button that
     * appears to do nothing.
     */
    fun clearArtwork(track: Track) {
        if (track.appCoverPath == null) {
            _artworkNotice.value = ArtworkNotice(
                track.id,
                "This cover is inside the file itself. The app does not rewrite your audio files, " +
                    "so it cannot remove it."
            )
            return
        }
        viewModelScope.launch {
            val key = ArtworkKey.albumKey(track.artist, track.album, track.filePath)
            val dropped = runCatching { artworkRepository.clear(key) }.isSuccess
            _artworkNotice.value = ArtworkNotice(
                track.id,
                when {
                    !dropped -> "The cover could not be dropped. Try again."
                    track.albumArtUri != null ->
                        "Cover dropped. This album shows the art inside the file again."
                    else -> "Cover dropped. This album has no cover now."
                }
            )
        }
    }

    /** Writes his playlists and favourites down now, without waiting for a scan. */
    fun backupLibrary() {
        viewModelScope.launch {
            val file = runCatching { backupRepository.backupNow() }.getOrNull()
            _backupMessage.value = if (file == null) {
                "Nothing to back up yet"
            } else {
                "Backed up to " + file.name
            }
        }
    }

    /** Puts the newest backup back, beside anything that already exists. */
    fun restoreLibrary() {
        viewModelScope.launch {
            val snapshot = runCatching { backupRepository.latest() }.getOrNull()
            if (snapshot == null) {
                _backupMessage.value = "No backup found yet"
                return@launch
            }
            val report = runCatching { backupRepository.restore(snapshot) }.getOrNull()
            _backupMessage.value = when {
                report == null -> "The backup could not be restored"
                report.playlistsCreated == 0 && report.favouritesRestored == 0 ->
                    "Nothing in the backup matched the library"
                report.tracksMissing > 0 ->
                    "Restored " + report.playlistsCreated + " playlists and " +
                        report.favouritesRestored + " favourites, " + report.tracksMissing +
                        " tracks are not in the library any more"
                else ->
                    "Restored " + report.playlistsCreated + " playlists and " +
                        report.favouritesRestored + " favourites"
            }
        }
    }

    fun dismissBackupMessage() {
        _backupMessage.value = null
    }

    private companion object {
        /** One save per ten position updates, which the player emits about once a second. */
        const val POSITION_SAVE_TICKS = 10

        /** The most a .m3u file can be and still be read in one go. A playlist is text and tiny. */
        const val MAX_M3U_BYTES = 4 * 1024 * 1024

        /** Where the small settings that have no screen of their own are kept. */
        const val PREFERENCES = "zr7_settings"

        const val KEY_SHUFFLE_MODE = "shuffle_mode"
    }

    private fun writeArtist(track: Track, artist: String) {
        viewModelScope.launch {
            runCatching {
                val stored = trackRepository.getTrackById(track.id) ?: return@runCatching
                metadataOverrides.put(
                    stored,
                    TrackOverrideEntity.FIELD_ARTIST,
                    artist,
                    TrackOverrideEntity.SOURCE_USER
                )
            }
        }
    }


    fun togglePlayback() {
        when (val state = exoPlayer.playbackState.value) {
            is PlaybackState.Playing -> exoPlayer.pause()
            is PlaybackState.Paused -> exoPlayer.play()
            else -> { /* do nothing */ }
        }
    }
}



/** One found cover, with the downloaded file that shows it. */
data class ArtworkPreview(val candidate: ArtworkKey.Candidate, val path: String)

/** Everything the library redraw depends on, gathered in one place. */
private data class Library(
    val stored: List<com.example.audioplayer.data.TrackEntity>,
    val folders: List<String>,
    val corrections: List<TrackOverrideEntity>,
    val artwork: List<AlbumArtworkEntity>
)
