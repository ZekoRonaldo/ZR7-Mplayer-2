package com.example.audioplayer.data

import android.content.Context
import com.example.audioplayer.domain.LibraryBackup
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Writes down his playlists and favourites, and puts them back.
 *
 * The reason this exists: a scan can change the library, and a scan that goes wrong must not be
 * able to cost him the lists he built by hand. A snapshot is taken before every scan, the last few
 * are kept, and a restore never overwrites a playlist that already exists: it adds one beside it.
 */
@Singleton
class BackupRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /** What a restore did, so the screen can say it plainly instead of claiming success. */
    data class RestoreReport(
        val playlistsCreated: Int,
        val tracksRestored: Int,
        val tracksMissing: Int,
        val favouritesRestored: Int
    )

    private val db: AppDatabase
        get() = AppDatabase.getDatabase(context)

    private val backupDir: File
        get() = File(context.filesDir, "backups").apply { mkdirs() }

    /** Reads the library as a snapshot, without touching a single audio file. */
    suspend fun snapshot(): LibraryBackup.Snapshot = withContext(Dispatchers.IO) {
        val tracksById = db.trackDao().getAllTracksOnce().associateBy { it.id }
        val playlists = db.playlistDao().getAllPlaylists().first().map { playlist ->
            val refs = db.playlistDao().getPlaylistTrackRefs(playlist.id)
                .sortedBy { it.position }
                .mapNotNull { ref -> tracksById[ref.trackId] }
                .map { track ->
                    LibraryBackup.TrackRef(
                        path = track.filePath,
                        title = track.title,
                        artist = track.artist,
                        durationMs = track.durationMs
                    )
                }
            LibraryBackup.PlaylistBackup(playlist.name, refs)
        }
        val favourites = tracksById.values.filter { it.isFavorite }.map { track ->
            LibraryBackup.TrackRef(
                path = track.filePath,
                title = track.title,
                artist = track.artist,
                durationMs = track.durationMs
            )
        }
        LibraryBackup.Snapshot(
            version = LibraryBackup.VERSION,
            createdAt = System.currentTimeMillis(),
            favourites = favourites,
            playlists = playlists
        )
    }

    /** Writes a snapshot and keeps the newest few, so a bad restore has something to go back to. */
    suspend fun backupNow(): File? = withContext(Dispatchers.IO) {
        runCatching {
            val snapshot = snapshot()
            if (snapshot.isEmpty) return@runCatching null
            val file = File(backupDir, "backup-" + snapshot.createdAt + ".json")
            file.writeText(toJson(snapshot))
            prune()
            file
        }.getOrNull()
    }

    /** The newest snapshot on disk, if there is one. */
    suspend fun latest(): LibraryBackup.Snapshot? = withContext(Dispatchers.IO) {
        runCatching {
            val newest = backupDir.listFiles { file -> file.name.endsWith(".json") }
                ?.maxByOrNull { it.lastModified() }
                ?: return@runCatching null
            fromJson(newest.readText())
        }.getOrNull()
    }

    /**
     * Puts a snapshot back: playlists beside any that already exist, favourites on their tracks.
     *
     * The whole restore runs in one database transaction. If anything fails partway, the transaction
     * is rolled back and he is left with exactly the library he had before, not half of the backup
     * and half of the old state.
     */
    suspend fun restore(snapshot: LibraryBackup.Snapshot): RestoreReport = withContext(Dispatchers.IO) {
        db.withTransaction { restoreInside(snapshot) }
    }

    private suspend fun restoreInside(snapshot: LibraryBackup.Snapshot): RestoreReport {
        val tracks = db.trackDao().getAllTracksOnce()
        val known = tracks.map { LibraryBackup.KnownTrack(it.filePath, it.title, it.durationMs) }
        var missing = 0
        var restored = 0

        var favourites = 0
        for (ref in snapshot.favourites) {
            val index = LibraryBackup.matchIndex(ref, known)
            if (index < 0) {
                missing++
                continue
            }
            db.trackDao().setFavorite(tracks[index].id, true)
            favourites++
        }

        val taken = db.playlistDao().getAllPlaylists().first().map { it.name }.toMutableSet()
        var created = 0
        for (playlist in snapshot.playlists) {
            val name = LibraryBackup.freeName(playlist.name, taken)
            taken.add(name)
            val playlistId = db.playlistDao().insertPlaylist(
                PlaylistEntity(name = name, coverArtUri = null, createdAt = System.currentTimeMillis())
            )
            created++
            playlist.tracks.forEachIndexed { position, ref ->
                val index = LibraryBackup.matchIndex(ref, known)
                if (index < 0) {
                    missing++
                    return@forEachIndexed
                }
                db.playlistDao().insertPlaylistTrack(
                    PlaylistTrackCrossRef(playlistId = playlistId, trackId = tracks[index].id, position = position)
                )
                restored++
            }
        }

        return RestoreReport(
            playlistsCreated = created,
            tracksRestored = restored,
            tracksMissing = missing,
            favouritesRestored = favourites
        )
    }

    fun toJson(snapshot: LibraryBackup.Snapshot): String {
        val root = JSONObject()
        root.put("version", snapshot.version)
        root.put("createdAt", snapshot.createdAt)
        root.put("favourites", tracksJson(snapshot.favourites))
        val playlists = JSONArray()
        for (playlist in snapshot.playlists) {
            val row = JSONObject()
            row.put("name", playlist.name)
            row.put("tracks", tracksJson(playlist.tracks))
            playlists.put(row)
        }
        root.put("playlists", playlists)
        return root.toString(2)
    }

    fun fromJson(text: String): LibraryBackup.Snapshot? = runCatching {
        val root = JSONObject(text)
        val favourites = readTracks(root.optJSONArray("favourites"))
        val playlists = ArrayList<LibraryBackup.PlaylistBackup>()
        val array = root.optJSONArray("playlists") ?: JSONArray()
        for (index in 0 until array.length()) {
            val row = array.optJSONObject(index) ?: continue
            playlists.add(
                LibraryBackup.PlaylistBackup(
                    name = row.optString("name"),
                    tracks = readTracks(row.optJSONArray("tracks"))
                )
            )
        }
        LibraryBackup.Snapshot(
            version = root.optInt("version", LibraryBackup.VERSION),
            createdAt = root.optLong("createdAt"),
            favourites = favourites,
            playlists = playlists
        )
    }.getOrNull()

    private fun tracksJson(tracks: List<LibraryBackup.TrackRef>): JSONArray {
        val array = JSONArray()
        for (track in tracks) {
            val row = JSONObject()
            row.put("path", track.path)
            row.put("title", track.title)
            row.put("artist", track.artist)
            row.put("durationMs", track.durationMs)
            array.put(row)
        }
        return array
    }

    private fun readTracks(array: JSONArray?): List<LibraryBackup.TrackRef> {
        if (array == null) return emptyList()
        val out = ArrayList<LibraryBackup.TrackRef>()
        for (index in 0 until array.length()) {
            val row = array.optJSONObject(index) ?: continue
            out.add(
                LibraryBackup.TrackRef(
                    path = row.optString("path"),
                    title = row.optString("title"),
                    artist = row.optString("artist"),
                    durationMs = row.optLong("durationMs")
                )
            )
        }
        return out
    }

    private fun prune() {
        val files = backupDir.listFiles { file -> file.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            ?: return
        files.drop(KEEP).forEach { it.delete() }
    }

    private companion object {
        const val KEEP = 5
    }
}
