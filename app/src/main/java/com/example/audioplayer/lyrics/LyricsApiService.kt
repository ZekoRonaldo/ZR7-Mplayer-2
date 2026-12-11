package com.example.audioplayer.lyrics


import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONObject


/**
 * Online lyrics API client.
 *
 * Currently integrates with Genius API (https://docs.genius.com).
 * Set GENIUS_API_ACCESS_TOKEN in environment or pass via [apiToken].
 *
 * Falls back gracefully when no token is configured or network is unavailable.
 */
class LyricsApiService private constructor(
    private val context: Context,
    private val apiToken: String? = null
) {


    private val GENIUS_SEARCH_URL = "https://api.genius.com/search"
    private val GENIUS_SONG_URL = "https://api.genius.com/songs/"
    private val LRCLIB_GET_URL = "https://lrclib.net/api/get"


    interface Listener {
        fun onLyricsFound(lyrics: String, source: String)
        fun onLyricsNotFound()
        fun onError(throwable: Throwable)
    }


    suspend fun searchLyrics(artist: String, title: String, onResult: (String, String) -> Unit) {
        searchLyrics(artist, title, object : Listener {
            override fun onLyricsFound(lyrics: String, source: String) = onResult(lyrics, source)
            override fun onLyricsNotFound() = onResult("", "")
            override fun onError(throwable: Throwable) = onResult("", "")
        })
    }


    suspend fun searchLyrics(
        artist: String,
        title: String,
        listener: Listener
    ) {
        // Try Genius API if a token is configured.
        val token = apiToken
        if (token != null) {
            try {
                val result = searchGenius(token, artist, title)
                if (result.isNotEmpty()) {
                    listener.onLyricsFound(result, "Genius")
                    return
                }
            } catch (_: Exception) {
                // One failed call should not stop the public source from being tried.
            }
        }

        // LRCLIB is free and needs no key, so online lyrics work without any setup.
        try {
            val result = searchLrclib(artist, title)
            if (result.isNotEmpty()) {
                listener.onLyricsFound(result, "LRCLIB")
                return
            }
        } catch (_: Exception) {
            // Offline or refused: report no lyrics rather than an error.
        }
        listener.onLyricsNotFound()
    }


    private suspend fun searchGenius(token: String, artist: String, title: String): String {
        val query = URLEncoder.encode("$artist $title", "UTF-8")
        val url = URL("$GENIUS_SEARCH_URL?q=$query")


        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.setRequestProperty("User-Agent", "ModernAudioPlayer/1.0")
        connection.connectTimeout = 10000
        connection.readTimeout = 10000


        return try {
            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val reader = BufferedReader(InputStreamReader(connection.inputStream))
                val response = reader.readText()
                reader.close()
                parseGeniusSearchResponse(response, artist, title)
            } else {
                ""
            }
        } finally {
            connection.disconnect()
        }
    }


    /**
     * Looks the track up on lrclib.net, which returns synced lyrics when it has them and plain
     * lyrics otherwise. No API key, so this is the path that works out of the box.
     */
    private suspend fun searchLrclib(artist: String, title: String): String {
        val url = URL(
            "$LRCLIB_GET_URL?artist_name=" + URLEncoder.encode(artist, "UTF-8") +
                "&track_name=" + URLEncoder.encode(title, "UTF-8")
        )
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.setRequestProperty("User-Agent", "ModernAudioPlayer/1.0")
        connection.connectTimeout = 10000
        connection.readTimeout = 10000

        return try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                ""
            } else {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(response)
                val synced = json.optString("syncedLyrics", "")
                if (synced.isNotBlank()) synced else json.optString("plainLyrics", "")
            }
        } finally {
            connection.disconnect()
        }
    }

    private suspend fun parseGeniusSearchResponse(json: String, artist: String, title: String): String {
        // Minimal JSON parsing without external dependencies
        // In production, use Moshi/Gson for robust parsing
        val songId = Regex("\\\"id\\\"\\s*:\\s*(\\d+)").find(json)?.groupValues?.getOrNull(1)?.toLongOrNull()
        if (songId == null) return ""


        // Fetch full song lyrics
        return fetchSongLyrics(songId)
    }


    private suspend fun fetchSongLyrics(songId: Long): String {
        val url = URL("$GENIUS_SONG_URL$songId?text_format=plain")
        val connection = url.openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        apiToken?.let { token ->
            connection.setRequestProperty("Authorization", "Bearer $token")
        }
        connection.setRequestProperty("User-Agent", "ModernAudioPlayer/1.0")
        connection.connectTimeout = 10000
        connection.readTimeout = 10000


        return try {
            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val reader = BufferedReader(InputStreamReader(connection.inputStream))
                val response = reader.readText()
                reader.close()
                extractLyricsFromGeniusResponse(response)
            } else {
                ""
            }
        } finally {
            connection.disconnect()
        }
    }


    private fun extractLyricsFromGeniusResponse(json: String): String {
        // Extract lyrics field from Genius song response
        val lyricsMarker = "\"lyrics\":"
        val startIdx = json.indexOf(lyricsMarker)
        if (startIdx == -1) return ""


        val valueStart = json.indexOf('"', startIdx + lyricsMarker.length)
        if (valueStart == -1) return ""


        val valueEnd = json.indexOf('"', valueStart + 1)
        if (valueEnd == -1) return ""


        val rawLyrics = json.substring(valueStart + 1, valueEnd)
        return rawLyrics
            .replace("\\n", "\n")
            .replace("\\\"", "\"")
            .trim()
    }


    private fun extractJsonField(json: String, field: String): String? {
        val idx = json.indexOf(field)
        if (idx == -1) return null
        val start = json.indexOf('"', idx + field.length)
        if (start == -1) return null
        val end = json.indexOf('"', start + 1)
        if (end == -1) return null
        return json.substring(start + 1, end)
    }


    companion object {
        @Volatile
        private var INSTANCE: LyricsApiService? = null


        fun getInstance(context: Context): LyricsApiService {
            return INSTANCE ?: synchronized(this) {
                val token = System.getenv("GENIUS_API_ACCESS_TOKEN")
                INSTANCE = LyricsApiService(context.applicationContext, token)
                INSTANCE!!
            }
        }
    }
}
