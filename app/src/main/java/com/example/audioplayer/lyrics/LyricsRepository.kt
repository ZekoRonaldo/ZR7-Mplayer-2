package com.example.audioplayer.lyrics


import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.example.audioplayer.domain.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File


class LyricsRepository(private val context: Context) {

    companion object {
        @Volatile
        private var instance: LyricsRepository? = null

        /** One repository per process, so the cache and the current lyrics are shared. */
        fun getInstance(context: Context): LyricsRepository =
            instance ?: synchronized(this) {
                instance ?: LyricsRepository(context.applicationContext).also { instance = it }
            }
    }


    private val parser = LyricsParser()
    private val apiService = LyricsApiService.getInstance(context)
    private val cache = mutableMapOf<Long, List<LyricsLine>>()


    private val _currentLyrics = MutableStateFlow<List<LyricsLine>>(emptyList())
    val currentLyrics: StateFlow<List<LyricsLine>> = _currentLyrics.asStateFlow()


    private val _lyricsSource = MutableStateFlow<String?>(null)
    val lyricsSource: StateFlow<String?> = _lyricsSource.asStateFlow()


    /**
     * True when the lyrics carry timestamps, so the screen can highlight the current line.
     * Plain lyrics have no timing and are shown as a block instead.
     */
    private val _isSynced = MutableStateFlow(true)
    val isSynced: StateFlow<Boolean> = _isSynced.asStateFlow()


    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()


    private val scope = CoroutineScope(Dispatchers.Main)
    private var loadJob: Job? = null


    /** Fills the cache synchronously, for design captures where no dispatcher is settled. */
    internal fun seedLyrics(trackId: Long, lines: List<LyricsLine>, source: String = "Local .lrc") {
        cache[trackId] = lines
        _currentLyrics.value = lines
        _isSynced.value = true
        _lyricsSource.value = source
        _isLoading.value = false
    }


    fun loadLyricsForTrack(track: Track) {
        loadJob?.cancel()
        loadJob = scope.launch {
            // Check cache first
            if (cache.containsKey(track.id)) {
                _currentLyrics.value = cache[track.id] ?: emptyList()
                _isSynced.value = true
                _lyricsSource.value = "Cache"
                return@launch
            }


            _isLoading.value = true


            // Try to find .lrc file next to the audio file
            val localLrc = readLocalLrc(track)
            if (localLrc != null) {
                val lines = parser.parse(localLrc)
                cache[track.id] = lines
                _currentLyrics.value = lines
                _isSynced.value = true
                _lyricsSource.value = "Local .lrc"
                _isLoading.value = false
                return@launch
            }


            // Fall back to online API
            try {
                val lyrics = withContext(Dispatchers.IO) {
                    fetchOnlineLyrics(track.artist, track.title, track.durationMs)
                }
                if (lyrics.isNotEmpty()) {
                    val timed = parser.parse(lyrics)
                    val lines = timed.ifEmpty { parser.parsePlainText(lyrics) }
                    cache[track.id] = lines
                    _currentLyrics.value = lines
                    _isSynced.value = timed.isNotEmpty()
                    _lyricsSource.value = "Online API"
                } else {
                    _currentLyrics.value = emptyList()
                    _isSynced.value = true
                    _lyricsSource.value = null
                }
            } catch (e: Exception) {
                _currentLyrics.value = emptyList()
                _lyricsSource.value = null
            } finally {
                _isLoading.value = false
            }
        }
    }


    /**
     * Reads the .lrc file that sits next to the audio file, and returns null when there is none.
     *
     * The library is stored as MediaStore content:// URIs, so the audio file is located through
     * the content resolver first and the .lrc is then opened either from the filesystem (where the
     * process may still read it) or from MediaStore itself. Rows that still carry a plain path, as
     * the pre-MediaStore library did, keep working through the same file lookup.
     */
    private suspend fun readLocalLrc(track: Track): String? = withContext(Dispatchers.IO) {
        val uri = runCatching { Uri.parse(track.filePath) }.getOrNull()
        val audioPath = when {
            uri != null && uri.scheme == ContentResolver.SCHEME_CONTENT -> queryAudioPath(uri)
            track.filePath.isNotEmpty() -> track.filePath
            else -> null
        } ?: return@withContext null
        val lrcFile = lrcFileFor(File(audioPath)) ?: return@withContext null
        readLrcFromFile(lrcFile) ?: readLrcFromMediaStore(lrcFile)
    }


    private fun lrcFileFor(audioFile: File): File? {
        val parent = audioFile.parentFile ?: return null
        return File(parent, audioFile.nameWithoutExtension + ".lrc")
    }


    /** Asks MediaStore for the filesystem path behind a content:// audio URI. */
    private fun queryAudioPath(uri: Uri): String? = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(MediaStore.Audio.Media.DATA),
            null,
            null,
            null
        )?.use { cursor ->
            val column = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            if (column >= 0 && cursor.moveToFirst()) cursor.getString(column) else null
        }
    }.getOrNull()


    private fun readLrcFromFile(lrcFile: File): String? = runCatching {
        if (lrcFile.isFile) lrcFile.readText() else null
    }.getOrNull()


    /** Opens the .lrc through MediaStore, for storage the app can only reach by content URI. */
    private fun readLrcFromMediaStore(lrcFile: File): String? = runCatching {
        val filesUri = MediaStore.Files.getContentUri("external")
        context.contentResolver.query(
            filesUri,
            arrayOf(MediaStore.Files.FileColumns._ID),
            "${MediaStore.Files.FileColumns.DATA} = ?",
            arrayOf(lrcFile.absolutePath),
            null
        )?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID))
            context.contentResolver.openInputStream(ContentUris.withAppendedId(filesUri, id))
                ?.bufferedReader()
                ?.use { it.readText() }
        }
    }.getOrNull()


    private suspend fun fetchOnlineLyrics(artist: String, title: String, durationMs: Long): String {
        var result = ""
        apiService.searchLyrics(artist, title, durationMs) { lyrics, source ->
            result = lyrics
            _lyricsSource.value = source
        }
        return result
    }


    fun getCurrentLine(positionMs: Long): LyricsLine? {
        val lines = _currentLyrics.value
        if (lines.isEmpty()) return null


        var current: LyricsLine? = null
        for (line in lines) {
            if (line.timeMs <= positionMs) {
                current = line
            } else {
                break
            }
        }
        return current
    }


    fun clear() {
        loadJob?.cancel()
        _currentLyrics.value = emptyList()
        _lyricsSource.value = null
    }
}
