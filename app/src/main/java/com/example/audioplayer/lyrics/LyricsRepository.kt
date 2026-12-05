package com.example.audioplayer.lyrics

import android.content.Context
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

    private val parser = LyricsParser()
    private val apiService = LyricsApiService.getInstance(context)
    private val cache = mutableMapOf<Long, List<LyricsLine>>()

    private val _currentLyrics = MutableStateFlow<List<LyricsLine>>(emptyList())
    val currentLyrics: StateFlow<List<LyricsLine>> = _currentLyrics.asStateFlow()

    private val _lyricsSource = MutableStateFlow<String?>(null)
    val lyricsSource: StateFlow<String?> = _lyricsSource.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.Main)
    private var loadJob: Job? = null

    fun loadLyricsForTrack(track: Track) {
        loadJob?.cancel()
        loadJob = scope.launch {
            // Check cache first
            if (cache.containsKey(track.id)) {
                _currentLyrics.value = cache[track.id] ?: emptyList()
                _lyricsSource.value = "Cache"
                return@launch
            }

            _isLoading.value = true

            // Try to find .lrc file next to the audio file
            val audioFile = File(track.filePath)
            val lrcPath = audioFile.parent + File.separator + audioFile.nameWithoutExtension + ".lrc"

            val lrcFile = File(lrcPath)
            if (lrcFile.exists()) {
                val lines = parser.parseFile(lrcPath)
                cache[track.id] = lines
                _currentLyrics.value = lines
                _lyricsSource.value = "Local .lrc"
                _isLoading.value = false
                return@launch
            }

            // Fall back to online API
            try {
                val lyrics = withContext(Dispatchers.IO) {
                    fetchOnlineLyrics(track.artist, track.title)
                }
                if (lyrics.isNotEmpty()) {
                    val lines = parser.parse(lyrics)
                    cache[track.id] = lines
                    _currentLyrics.value = lines
                    _lyricsSource.value = "Online API"
                } else {
                    _currentLyrics.value = emptyList()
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

    private suspend fun fetchOnlineLyrics(artist: String, title: String): String {
        var result = ""
        apiService.searchLyrics(artist, title) { lyrics, source ->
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