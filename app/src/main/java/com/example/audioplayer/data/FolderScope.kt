package com.example.audioplayer.data

/**
 * Where a chosen folder lives: the volume it sits on and the path inside that volume.
 *
 * Plain data with no Android types, so the query a scan runs can be tested without a device.
 */
data class ScopedFolder(
    val volume: String,
    val relativePath: String
) {
    /** True when the user picked a whole volume, such as "Internal storage". */
    val isVolumeRoot: Boolean get() = relativePath.isEmpty()
}

/** One MediaStore query that reads a single chosen folder. */
data class FolderQuery(
    val selection: String,
    val selectionArgs: Array<String>
)

/**
 * Turns the folders the user chose into MediaStore selections, and decides whether a stored track
 * belongs to them.
 *
 * MediaStore moved from the DATA column to RELATIVE_PATH and VOLUME_NAME in Android 10 (API 29), so
 * a folder maps to a different clause on either side of that line:
 *
 * - Android 10 and later: `volume_name = ?` for the volume, plus `relative_path LIKE ?` holding the
 *   folder path with a trailing slash, because RELATIVE_PATH always ends in one.
 * - Android 9 and earlier: `_data LIKE ?` against the folder's full path, which starts with
 *   "/storage/emulated/0" on internal storage and "/storage/<volume id>" on a card.
 *
 * A chosen folder is never read with an unfiltered query. Even a volume root becomes a volume
 * filter, so picking "Internal storage" reads that volume instead of every volume on the device.
 *
 * The column names are plain strings on purpose: this file has to run in a JVM unit test without
 * the Android framework, the same reason MediaStoreScanner keeps its album art URI as a string.
 */
object FolderScope {

    /** What the tree picker calls internal storage. */
    const val PRIMARY_TREE_VOLUME = "primary"

    /** What MediaStore calls internal storage. */
    const val PRIMARY_MEDIA_VOLUME = "external_primary"

    /** The one part of every scan's selection: MediaStore must call the row music. */
    const val MUSIC_ONLY = "is_music != 0"

    private const val VOLUME_COLUMN = "volume_name"
    private const val RELATIVE_PATH_COLUMN = "relative_path"
    private const val DATA_COLUMN = "_data"

    /** Reads a tree document id such as "primary:Music/WhatsApp Audio" into a folder. */
    fun parse(docId: String): ScopedFolder? {
        val separator = docId.indexOf(':')
        if (separator <= 0) return null
        val volume = docId.substring(0, separator).trim()
        if (volume.isEmpty()) return null
        val path = docId.substring(separator + 1).trim().trim('/')
        return ScopedFolder(volume, path)
    }

    /** The MediaStore name of a tree volume. */
    fun mediaVolumeName(volume: String): String =
        if (volume == PRIMARY_TREE_VOLUME) PRIMARY_MEDIA_VOLUME else volume

    /** Where a volume's files sit on the filesystem before scoped storage. */
    fun legacyVolumeRoot(volume: String): String =
        if (volume == PRIMARY_TREE_VOLUME) "/storage/emulated/0" else "/storage/$volume"

    /**
     * The query that reads [folder] on a device running [sdk].
     *
     * Every query it returns carries the folder as a restriction: a volume filter for a volume
     * root, and a volume filter plus a path filter for a folder inside one.
     */
    fun queryFor(folder: ScopedFolder, sdk: Int): FolderQuery {
        val path = folder.relativePath.trim().trim('/')
        return if (sdk >= 29) queryOnScopedStorage(folder.volume, path) else queryOnLegacyStorage(folder.volume, path)
    }

    private fun queryOnScopedStorage(volume: String, path: String): FolderQuery {
        val volumeName = mediaVolumeName(volume)
        if (path.isEmpty()) {
            return FolderQuery("$MUSIC_ONLY AND $VOLUME_COLUMN = ?", arrayOf(volumeName))
        }
        return FolderQuery(
            "$MUSIC_ONLY AND $VOLUME_COLUMN = ? AND $RELATIVE_PATH_COLUMN LIKE ? ESCAPE '\\'",
            arrayOf(volumeName, "${escapeLike(path)}/%")
        )
    }

    private fun queryOnLegacyStorage(volume: String, path: String): FolderQuery {
        val root = legacyVolumeRoot(volume)
        val prefix = if (path.isEmpty()) "$root/" else "$root/${escapeLike(path)}/"
        return FolderQuery("$MUSIC_ONLY AND $DATA_COLUMN LIKE ? ESCAPE '\\'", arrayOf("$prefix%"))
    }

    /**
     * True when a stored track sits inside one of the chosen folders.
     *
     * [volumeName] and [relativePath] are what the scan stored for the track. A track that was
     * stored before the app recorded where it lives has an empty volume, which counts as outside
     * every folder: the honest answer is that its folder is unknown.
     */
    fun contains(folders: List<ScopedFolder>, volumeName: String, relativePath: String): Boolean {
        if (folders.isEmpty()) return true
        val trackVolume = volumeName.trim()
        val trackPath = relativePath.trim().trim('/')
        return folders.any { folder ->
            if (mediaVolumeName(folder.volume) != trackVolume) return@any false
            if (folder.isVolumeRoot) return@any true
            val folderPath = folder.relativePath.trim().trim('/')
            trackPath == folderPath || trackPath.startsWith("$folderPath/")
        }
    }

    private fun escapeLike(value: String): String = value
        .replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_")
}
