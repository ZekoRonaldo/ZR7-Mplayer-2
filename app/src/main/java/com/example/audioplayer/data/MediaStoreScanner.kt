package com.example.audioplayer.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads the device's music library out of MediaStore.
 *
 * Every row is stored as a content:// URI rather than a filesystem path, so playback keeps
 * working on Android 10 and later where direct file access to shared storage is not allowed.
 *
 * A scan reads either the whole device or only the folders the user chose. A chosen folder is
 * never read with an unfiltered query: [FolderScope] turns it into a volume filter plus a path
 * filter, and the root of a volume becomes a filter on that volume rather than a read of
 * everything. Each row also records the volume and path it came from, so the library can show
 * only the tracks inside the chosen folders without deleting anything.
 */
@Singleton
class MediaStoreScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /** Everything MediaStore reports as music, across every volume. */
    suspend fun scan(): ScanResult = withContext(Dispatchers.IO) {
        val causes = mutableListOf<ArtistReport.Cause>()
        ScanResult(
            tracks = readTracks(FolderScope.MUSIC_ONLY, null, null, causes),
            folders = emptyList(),
            artist = ArtistReport.of(causes)
        )
    }

    /**
     * The music that lives inside the folders the user chose.
     *
     * A folder is only read when the app still holds a persisted read grant for its tree URI.
     * Anything that cannot be read - a revoked grant, a folder that no longer exists, a URI we
     * cannot turn into a MediaStore query - comes back as [FolderState.UNAVAILABLE] with no rows,
     * and the caller must treat those rows as unknown rather than as deleted.
     */
    suspend fun scanFolders(folderUris: List<String>): ScanResult = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<TrackEntity>()
        val statuses = mutableListOf<FolderStatus>()
        val causes = mutableListOf<ArtistReport.Cause>()

        for (raw in folderUris) {
            val treeUri = runCatching { Uri.parse(raw) }.getOrNull()
            val folder = treeUri?.let { scopeOf(it) }
            if (treeUri == null || folder == null || !hasPersistedRead(treeUri)) {
                statuses += FolderStatus(raw, FolderState.UNAVAILABLE, 0)
                continue
            }

            // Always a filtered query: the volume, plus the path when the user picked a folder
            // inside a volume. There is no branch here that falls back to reading everything.
            val query = FolderScope.queryFor(folder, Build.VERSION.SDK_INT)
            val rows = readTracks(query.selection, query.selectionArgs, folder, causes)
            tracks += rows
            statuses += FolderStatus(
                uri = raw,
                state = if (rows.isEmpty()) FolderState.EMPTY else FolderState.SCANNED,
                trackCount = rows.size
            )
        }

        ScanResult(
            tracks = tracks.distinctBy { it.filePath },
            folders = statuses,
            artist = ArtistReport.of(causes)
        )
    }

    /** The volume and path behind a picked folder, or null when the URI is not a tree we can read. */
    fun scopeOf(treeUri: Uri): ScopedFolder? = runCatching {
        FolderScope.parse(DocumentsContract.getTreeDocumentId(treeUri))
    }.getOrNull()

    /** The same, from the stored string form, for the screens that only hold the URI text. */
    fun scopeOf(raw: String): ScopedFolder? =
        runCatching { Uri.parse(raw) }.getOrNull()?.let { scopeOf(it) }

    /** True when the app still holds the read grant taken when the folder was picked. */
    fun hasPersistedRead(treeUri: Uri): Boolean =
        context.contentResolver.persistedUriPermissions.any {
            it.uri == treeUri && it.isReadPermission
        }

    /**
     * Reads the rows [selection] matches.
     *
     * [folder] is the chosen folder the query belongs to, or null for a whole-device scan. It says
     * which volume the rows came from and where that volume starts on the filesystem, which is how
     * a row learns its own volume and path on Android 9 and earlier.
     */
    @Suppress("DEPRECATION")
    private fun readTracks(
        selection: String,
        selectionArgs: Array<String>?,
        folder: ScopedFolder?,
        causes: MutableList<ArtistReport.Cause>
    ): List<TrackEntity> {
        val scopedStorage = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED
        )
        if (scopedStorage) {
            projection += MediaStore.Audio.Media.RELATIVE_PATH
            projection += MediaStore.Audio.Media.VOLUME_NAME
        }
        // The album artist is where a name often hides when the track artist is empty. The column
        // only exists from Android 11, so it is read where it can be and skipped where it cannot.
        val hasAlbumArtist = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        if (hasAlbumArtist) {
            projection += MediaStore.Audio.Media.ALBUM_ARTIST
        }
        if (!scopedStorage) {
            projection += MediaStore.Audio.Media.DATA
        }

        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"
        val scanned = mutableListOf<TrackEntity>()
        val queryVolume = folder?.let { FolderScope.mediaVolumeName(it.volume) } ?: ""
        val legacyRoot = folder?.let { FolderScope.legacyVolumeRoot(it.volume) }

        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection.toTypedArray(),
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val relativeColumn = if (scopedStorage) {
                cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                -1
            }
            val volumeColumn = if (scopedStorage) {
                cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.VOLUME_NAME)
            } else {
                -1
            }
            val albumArtistColumn = if (hasAlbumArtist) {
                cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ARTIST)
            } else {
                -1
            }
            val dataColumn = if (scopedStorage) {
                -1
            } else {
                cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            }

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val albumId = cursor.getLong(albumIdColumn)
                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id
                )

                val volumeName: String
                val relativePath: String
                if (scopedStorage) {
                    volumeName = cursor.getString(volumeColumn).orEmpty().ifEmpty { queryVolume }
                    relativePath = cursor.getString(relativeColumn).orEmpty().trim('/')
                } else {
                    val data = cursor.getString(dataColumn).orEmpty()
                    volumeName = queryVolume
                    relativePath = if (legacyRoot != null && data.startsWith("$legacyRoot/")) {
                        data.removePrefix("$legacyRoot/").trim('/')
                    } else {
                        ""
                    }
                }

                val rawTitle = cursor.getString(titleColumn)
                val rawArtist = cursor.getString(artistColumn)
                val rawAlbumArtist = if (albumArtistColumn >= 0) {
                    cursor.getString(albumArtistColumn)
                } else {
                    null
                }
                causes += ArtistReport.causeOf(rawArtist, rawAlbumArtist, rawTitle)

                scanned += TrackEntity(
                    title = rawTitle ?: "Unknown title",
                    artist = rawArtist ?: "Unknown artist",
                    album = cursor.getString(albumColumn) ?: "Unknown album",
                    durationMs = cursor.getLong(durationColumn),
                    filePath = contentUri.toString(),
                    albumArtUri = ContentUris.withAppendedId(Uri.parse(ALBUM_ART_BASE), albumId).toString(),
                    genre = null,
                    dateAdded = cursor.getLong(dateAddedColumn) * 1000L,
                    isFavorite = false,
                    volumeName = volumeName,
                    relativePath = relativePath
                )
            }
        }
        return scanned
    }

    private companion object {
        // Kept as a plain string so loading this class does not need the Android framework: the
        // URI is parsed where it is used, which keeps the class usable in a JVM unit test.
        const val ALBUM_ART_BASE = "content://media/external/audio/albumart"
    }
}

/** What happened to one chosen folder in a scan. */
enum class FolderState { SCANNED, EMPTY, UNAVAILABLE }

data class FolderStatus(
    val uri: String,
    val state: FolderState,
    val trackCount: Int
)

/** Everything one scan read, plus how each chosen folder went. */
data class ScanResult(
    val tracks: List<TrackEntity>,
    val folders: List<FolderStatus>,
    val artist: ArtistReport = ArtistReport.EMPTY
)

/**
 * The changes a scan is allowed to make to the stored library.
 *
 * There is no list of rows to delete, because a scan does not delete: a track the scan did not see
 * stays where it is and is marked in the library, and the clean-up on the library screen is the one
 * place a row is ever removed.
 */
data class MergePlan(
    val toInsert: List<TrackEntity>,
    val added: Int,
    val updated: Int,
    val notFound: Int,
    val refused: Boolean,
    val refusalReason: String?
)

/** What the library screen shows after a scan. */
data class ScanReport(
    val scannedCount: Int,
    val added: Int,
    val updated: Int,
    val notFound: Int,
    val folders: List<FolderStatus>,
    val refused: Boolean,
    val refusalReason: String?,
    val message: String,
    val artist: ArtistReport = ArtistReport.EMPTY
) {
    companion object {
        fun of(result: ScanResult, plan: MergePlan): ScanReport {
            val unavailable = result.folders.filter { it.state == FolderState.UNAVAILABLE }
            val empty = result.folders.filter { it.state == FolderState.EMPTY }
            val message = when {
                plan.refused -> plan.refusalReason ?: "Nothing was changed."
                result.folders.isEmpty() -> buildString {
                    append("Scanned the whole device: ${plan.added} added, ${plan.updated} already there")
                    if (plan.notFound > 0) {
                        append(", ${plan.notFound} not found and kept, marked as missing")
                    }
                    append(".")
                }
                else -> buildString {
                    append("Scanned ${result.folders.size - unavailable.size} of ${result.folders.size} folders: ")
                    append("${plan.added} added, ${plan.updated} already there")
                    if (plan.notFound > 0) append(", ${plan.notFound} not found and kept")
                    append(".")
                    if (unavailable.isNotEmpty()) append(" ${unavailable.size} folder(s) could not be read; their tracks were left alone.")
                    if (empty.isNotEmpty()) append(" ${empty.size} folder(s) had no music in them.")
                }
            }
            val artistLine = result.artist.summary()
            return ScanReport(
                scannedCount = result.tracks.size,
                added = plan.added,
                updated = plan.updated,
                notFound = plan.notFound,
                folders = result.folders,
                refused = plan.refused,
                refusalReason = plan.refusalReason,
                message = if (artistLine == null) message else "$message $artistLine",
                artist = result.artist
            )
        }
    }
}

/**
 * Decides what a scan may change.
 *
 * The rule this file exists to enforce: a scan never takes a track out of the library. A track it
 * did not see stays exactly where it is and is marked as missing, so a playlist place, a favourite
 * or a play count is never lost to a scan that looked in the wrong place. The one place a row is
 * ever deleted is the clean-up on the library screen, on his tap.
 *
 * The guard stays because a scan that sees far less than the library holds cannot be trusted to
 * say what is missing either: it is refused outright, which changes nothing and marks nothing. A
 * folder that fails to resolve produces no rows, which is indistinguishable from an empty folder,
 * so the safe reading is always "keep what is stored".
 */
object LibraryMergePolicy {

    /** Below this many stored tracks the guard stays out of the way: small libraries are normal. */
    const val GUARD_MIN_STORED = 20

    /** A pruning scan must keep at least this share of what is stored, or it is refused. */
    const val GUARD_MIN_KEPT_FRACTION = 0.6

    fun plan(existing: List<TrackEntity>, scanned: List<TrackEntity>, prune: Boolean): MergePlan {
        val scannedByPath = LinkedHashMap<String, TrackEntity>()
        scanned.forEach { scannedByPath[it.filePath] = it }
        val existingByPath = existing.associateBy { it.filePath }

        val added = scannedByPath.keys.count { it !in existingByPath }
        val updated = scannedByPath.size - added
        val missing = existing.filter { it.filePath !in scannedByPath }

        val floor = (existing.size * GUARD_MIN_KEPT_FRACTION).toInt()
        if (prune && existing.size >= GUARD_MIN_STORED && scannedByPath.size < floor) {
            return MergePlan(
                toInsert = emptyList(),
                added = 0,
                updated = 0,
                notFound = missing.size,
                refused = true,
                refusalReason = "Scan found ${scannedByPath.size} tracks against ${existing.size} stored, " +
                    "which is too few to trust. Nothing was changed and your library is intact."
            )
        }

        val toInsert = scannedByPath.values.map { fresh ->
            existingByPath[fresh.filePath]?.let { stored ->
                fresh.copy(id = stored.id, isFavorite = stored.isFavorite, rating = stored.rating)
            } ?: fresh
        }

        return MergePlan(
            toInsert = toInsert,
            added = added,
            updated = updated,
            notFound = missing.size,
            refused = false,
            refusalReason = null
        )
    }
}
