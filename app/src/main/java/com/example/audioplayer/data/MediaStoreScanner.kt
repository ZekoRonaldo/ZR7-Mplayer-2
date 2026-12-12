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
 */
@Singleton
class MediaStoreScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /** Everything MediaStore reports as music, across every volume. */
    suspend fun scan(): ScanResult = withContext(Dispatchers.IO) {
        ScanResult(tracks = readTracks(IS_MUSIC_ONLY, null), folders = emptyList())
    }

    /**
     * The music that lives inside the folders the user chose.
     *
     * A folder is only read when the app still holds a persisted read grant for its tree URI.
     * Anything that cannot be read - a revoked grant, a folder that no longer exists, a platform
     * without scoped storage - comes back as [FolderState.UNAVAILABLE] with no rows, and the caller
     * must treat those rows as unknown rather than as deleted.
     */
    suspend fun scanFolders(folderUris: List<String>): ScanResult = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<TrackEntity>()
        val statuses = mutableListOf<FolderStatus>()

        for (raw in folderUris) {
            val treeUri = runCatching { Uri.parse(raw) }.getOrNull()
            if (treeUri == null || !hasPersistedRead(treeUri)) {
                statuses += FolderStatus(raw, FolderState.UNAVAILABLE, 0)
                continue
            }
            val relative = runCatching { relativePathOf(treeUri) }.getOrNull()
            if (relative == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                statuses += FolderStatus(raw, FolderState.UNAVAILABLE, 0)
                continue
            }

            val rows = if (relative.isEmpty()) {
                readTracks(IS_MUSIC_ONLY, null)
            } else {
                readTracks(
                    "$IS_MUSIC_ONLY AND ${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ?",
                    arrayOf("$relative/%")
                )
            }
            tracks += rows
            statuses += FolderStatus(
                uri = raw,
                state = if (rows.isEmpty()) FolderState.EMPTY else FolderState.SCANNED,
                trackCount = rows.size
            )
        }

        ScanResult(tracks = tracks.distinctBy { it.filePath }, folders = statuses)
    }

    /** True when the app still holds the read grant taken when the folder was picked. */
    fun hasPersistedRead(treeUri: Uri): Boolean =
        context.contentResolver.persistedUriPermissions.any {
            it.uri == treeUri && it.isReadPermission
        }

    /**
     * The folder's path inside its volume, such as "Music/Sub", or an empty string when the user
     * picked the volume itself. Null when the tree URI is not one we can read.
     */
    private fun relativePathOf(treeUri: Uri): String? {
        val documentId = DocumentsContract.getTreeDocumentId(treeUri)
        return documentId.substringAfter(':', "").trim('/')
    }

    private fun readTracks(selection: String, selectionArgs: Array<String>?): List<TrackEntity> {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED
        )
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"
        val scanned = mutableListOf<TrackEntity>()

        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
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

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val albumId = cursor.getLong(albumIdColumn)
                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id
                )
                scanned += TrackEntity(
                    title = cursor.getString(titleColumn) ?: "Unknown title",
                    artist = cursor.getString(artistColumn) ?: "Unknown artist",
                    album = cursor.getString(albumColumn) ?: "Unknown album",
                    durationMs = cursor.getLong(durationColumn),
                    filePath = contentUri.toString(),
                    albumArtUri = ContentUris.withAppendedId(Uri.parse(ALBUM_ART_BASE), albumId).toString(),
                    genre = null,
                    dateAdded = cursor.getLong(dateAddedColumn) * 1000L,
                    isFavorite = false
                )
            }
        }
        return scanned
    }

    private companion object {
        private val IS_MUSIC_ONLY = MediaStore.Audio.Media.IS_MUSIC + " != 0"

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
    val folders: List<FolderStatus>
)

/** The changes a scan is allowed to make to the stored library. */
data class MergePlan(
    val toInsert: List<TrackEntity>,
    val idsToDelete: List<Long>,
    val added: Int,
    val updated: Int,
    val keptMissing: Int,
    val refused: Boolean,
    val refusalReason: String?
)

/** What the library screen shows after a scan. */
data class ScanReport(
    val scannedCount: Int,
    val added: Int,
    val updated: Int,
    val removed: Int,
    val keptMissing: Int,
    val folders: List<FolderStatus>,
    val refused: Boolean,
    val refusalReason: String?,
    val message: String
) {
    companion object {
        fun of(result: ScanResult, plan: MergePlan): ScanReport {
            val unavailable = result.folders.filter { it.state == FolderState.UNAVAILABLE }
            val empty = result.folders.filter { it.state == FolderState.EMPTY }
            val message = when {
                plan.refused -> plan.refusalReason ?: "Nothing was changed."
                result.folders.isEmpty() -> "Scanned the whole device: ${plan.added} added, ${plan.updated} already there."
                else -> buildString {
                    append("Scanned ${result.folders.size - unavailable.size} of ${result.folders.size} folders: ")
                    append("${plan.added} added, ${plan.updated} already there")
                    if (plan.idsToDelete.isNotEmpty()) append(", ${plan.idsToDelete.size} removed")
                    if (plan.keptMissing > 0) append(", ${plan.keptMissing} kept from before")
                    append(".")
                    if (unavailable.isNotEmpty()) append(" ${unavailable.size} folder(s) could not be read; their tracks were left alone.")
                    if (empty.isNotEmpty()) append(" ${empty.size} folder(s) had no music in them.")
                }
            }
            return ScanReport(
                scannedCount = result.tracks.size,
                added = plan.added,
                updated = plan.updated,
                removed = plan.idsToDelete.size,
                keptMissing = plan.keptMissing,
                folders = result.folders,
                refused = plan.refused,
                refusalReason = plan.refusalReason,
                message = message
            )
        }
    }
}

/**
 * Decides what a scan may change.
 *
 * The rule this file exists to enforce: a track that the scan did not see is never taken out of the
 * library unless the caller explicitly asked to prune, and even then a scan that would drop a large
 * share of the library is refused outright rather than applied. A folder that fails to resolve
 * produces no rows, which is indistinguishable from an empty folder, so the safe reading is always
 * "keep what is stored".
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
                idsToDelete = emptyList(),
                added = 0,
                updated = 0,
                keptMissing = missing.size,
                refused = true,
                refusalReason = "Scan found ${scannedByPath.size} tracks against ${existing.size} stored, " +
                    "which is too few to trust. Nothing was changed and your library is intact."
            )
        }

        val toInsert = scannedByPath.values.map { fresh ->
            existingByPath[fresh.filePath]?.let { stored ->
                fresh.copy(id = stored.id, isFavorite = stored.isFavorite)
            } ?: fresh
        }

        val idsToDelete = if (prune) missing.map { it.id } else emptyList()

        return MergePlan(
            toInsert = toInsert,
            idsToDelete = idsToDelete,
            added = added,
            updated = updated,
            keptMissing = if (prune) 0 else missing.size,
            refused = false,
            refusalReason = null
        )
    }
}
