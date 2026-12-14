package com.example.audioplayer.data

import android.content.Context
import com.example.audioplayer.domain.ArtworkKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Finds a cover for an album and keeps the one he picks.
 *
 * Both sources are free and need no key: the iTunes Search API and the Cover Art Archive, the
 * second reached through a MusicBrainz release search. Images are downloaded once into the app's
 * own cache, so a library with a hundred albums asks the network once per album, not once per
 * launch. Nothing is ever written into his audio files.
 */
@Singleton
class ArtworkRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val dao: AlbumArtworkDao
        get() = AppDatabase.getDatabase(context).albumArtworkDao()

    private val cacheDir: File
        get() = File(context.filesDir, "artwork").apply { mkdirs() }

    fun artwork(): kotlinx.coroutines.flow.Flow<List<AlbumArtworkEntity>> = dao.getAll()

    /** The cover he has already chosen for this album, if any. */
    suspend fun chosenPath(albumKey: String): String? =
        dao.chosen(albumKey)?.imagePath?.takeIf { it.isNotEmpty() && File(it).exists() }

    /** The covers he has turned down for this album. */
    suspend fun rejectedIds(albumKey: String): Set<String> =
        dao.getAllOnce()
            .filter { it.albumKey == albumKey && it.status == AlbumArtworkEntity.STATUS_REJECTED }
            .map { it.imageId }
            .toSet()

    /**
     * What a search came back with, including whether the sources answered at all.
     *
     * "No covers" and "the network is down" look identical from the outside - both end with nothing
     * to show - so the two are kept apart here and the screen says which one happened.
     */
    data class Lookup(
        val candidates: List<ArtworkKey.Candidate>,
        val candidatesSeen: Int,
        val reachedSources: Boolean
    )

    /**
     * Every cover both sources have for this album, best match first and with the ones he has
     * already turned down left out.
     */
    suspend fun suggestions(
        artist: String?,
        album: String?,
        albumKey: String
    ): Lookup = withContext(Dispatchers.IO) {
        if (album.isNullOrBlank()) return@withContext Lookup(emptyList(), 0, false)
        val found = ArrayList<ArtworkKey.Candidate>()
        var seen = 0
        var reached = false
        runCatching { fromITunes(artist, album) }.getOrNull()?.let {
            reached = true
            seen += it.size
            found.addAll(it)
        }
        runCatching { fromCoverArtArchive(artist, album) }.getOrNull()?.let {
            reached = true
            seen += it.size
            found.addAll(it)
        }
        val rejected = runCatching { rejectedIds(albumKey) }.getOrDefault(emptySet())
        Lookup(ArtworkKey.withoutRejected(ArtworkKey.rank(found, artist, album), rejected), seen, reached)
    }

    /** Downloads one cover into the cache without choosing it, so it can be shown as a choice. */
    suspend fun cache(candidate: ArtworkKey.Candidate): String? =
        withContext(Dispatchers.IO) { runCatching { download(candidate).absolutePath }.getOrNull() }

    /** Downloads a cover into the app's cache and remembers it as the album's cover. */
    suspend fun choose(
        albumKey: String,
        candidate: ArtworkKey.Candidate,
        artist: String?,
        album: String?
    ): String? = withContext(Dispatchers.IO) {
        val file = runCatching { download(candidate) }.getOrNull() ?: return@withContext null
        dao.clearChosen(albumKey)
        dao.upsert(
            AlbumArtworkEntity(
                albumKey = albumKey,
                imageId = candidate.id,
                imagePath = file.absolutePath,
                source = candidate.source,
                status = AlbumArtworkEntity.STATUS_CHOSEN,
                artistAtWrite = artist.orEmpty(),
                albumAtWrite = album.orEmpty(),
                createdAt = System.currentTimeMillis()
            )
        )
        file.absolutePath
    }

    /** Remembers that he does not want this cover, so it is not offered again. */
    suspend fun reject(
        albumKey: String,
        candidate: ArtworkKey.Candidate,
        artist: String?,
        album: String?
    ) = withContext(Dispatchers.IO) {
        dao.clearChosen(albumKey)
        dao.upsert(
            AlbumArtworkEntity(
                albumKey = albumKey,
                imageId = candidate.id,
                imagePath = "",
                source = candidate.source,
                status = AlbumArtworkEntity.STATUS_REJECTED,
                artistAtWrite = artist.orEmpty(),
                albumAtWrite = album.orEmpty(),
                createdAt = System.currentTimeMillis()
            )
        )
    }

    /** Drops the chosen cover, so the album goes back to whatever the file itself carries. */
    suspend fun clear(albumKey: String) = withContext(Dispatchers.IO) {
        dao.clearChosen(albumKey)
    }

    /** Null when the source could not be reached, so an outage is not reported as no covers. */
    private fun fromITunes(artist: String?, album: String): List<ArtworkKey.Candidate>? {
        val term = listOfNotNull(artist?.takeIf { it.isNotBlank() }, album).joinToString(" ")
        val url = "https://itunes.apple.com/search?term=" + URLEncoder.encode(term, "UTF-8") +
            "&entity=album&limit=5"
        val body = read(url, "application/json") ?: return null
        val results = JSONObject(body).optJSONArray("results") ?: return emptyList()
        val out = ArrayList<ArtworkKey.Candidate>()
        for (index in 0 until results.length()) {
            val row = results.optJSONObject(index) ?: continue
            val art = row.optString("artworkUrl100")
            if (art.isEmpty()) continue
            val id = row.optString("collectionId").ifEmpty { art }
            out.add(
                ArtworkKey.Candidate(
                    id = ArtworkKey.SOURCE_ITUNES + ":" + id,
                    url = art.replace("100x100bb", "600x600bb").replace("100x100", "600x600"),
                    source = ArtworkKey.SOURCE_ITUNES,
                    albumLabel = row.optString("collectionName"),
                    artistLabel = row.optString("artistName")
                )
            )
        }
        return out
    }

    /** Null when MusicBrainz could not be reached, for the same reason as above. */
    private fun fromCoverArtArchive(artist: String?, album: String): List<ArtworkKey.Candidate>? {
        val query = buildString {
            append("release:\"").append(album).append('"')
            if (!artist.isNullOrBlank()) append(" AND artist:\"").append(artist).append('"')
        }
        val searchUrl = "https://musicbrainz.org/ws/2/release?fmt=json&limit=3&query=" +
            URLEncoder.encode(query, "UTF-8")
        val body = read(searchUrl, "application/json") ?: return null
        val releases = JSONObject(body).optJSONArray("releases") ?: return emptyList()
        val out = ArrayList<ArtworkKey.Candidate>()
        for (index in 0 until releases.length()) {
            val release = releases.optJSONObject(index) ?: continue
            val releaseId = release.optString("id")
            if (releaseId.isEmpty()) continue
            val credit = release.optJSONArray("artist-credit")
                ?.optJSONObject(0)
                ?.optString("name")
                .orEmpty()
            out.add(
                ArtworkKey.Candidate(
                    id = ArtworkKey.SOURCE_COVER_ART + ":" + releaseId,
                    url = "https://coverartarchive.org/release/$releaseId/front-500",
                    source = ArtworkKey.SOURCE_COVER_ART,
                    albumLabel = release.optString("title"),
                    artistLabel = credit
                )
            )
        }
        return out
    }

    private fun download(candidate: ArtworkKey.Candidate): File {
        val target = File(cacheDir, sha1(candidate.id) + ".jpg")
        if (target.exists() && target.length() > 0L) return target
        val connection = (URL(candidate.url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            if (connection.responseCode !in 200..299) error("HTTP ${connection.responseCode}")
            connection.inputStream.use { input -> target.outputStream().use { output -> input.copyTo(output) } }
        } finally {
            connection.disconnect()
        }
        if (target.length() == 0L) error("empty image")
        return target
    }

    private fun read(address: String, accept: String): String? {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", accept)
            setRequestProperty("User-Agent", USER_AGENT)
        }
        return try {
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (error: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun sha1(value: String): String =
        MessageDigest.getInstance("SHA-1")
            .digest(value.toByteArray())
            .joinToString("") { byte -> "%02x".format(byte) }

    private companion object {
        // MusicBrainz asks for a way to reach whoever is calling; this is the app, not a person.
        const val USER_AGENT = "ZR7-Mplayer/1.0 ( https://github.com/ZekoRonaldo/ZR7-Mplayer-2 )"
    }
}
