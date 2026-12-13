package com.example.audioplayer.domain

/**
 * The library seen three ways: by album, by artist, and by the folders it lives in.
 *
 * All of it is worked out from the tracks that are already loaded, so browsing costs nothing extra
 * and there is no second index to keep in step with the scan.
 */
object LibraryBrowse {

    /** One album: what it is called, who it is by, and the tracks in it. */
    data class AlbumGroup(
        val key: String,
        val album: String,
        val artist: String,
        val coverUri: String?,
        val tracks: List<Track>
    ) {
        val trackCount: Int get() = tracks.size
    }

    /** One artist and the albums of theirs that are in the library. */
    data class ArtistGroup(
        val artist: String,
        val albums: List<AlbumGroup>,
        val trackCount: Int
    )

    /** One folder, with the tracks directly in it and the folders under it. */
    data class FolderNode(
        val path: String,
        val name: String,
        val tracks: List<Track>,
        val children: List<FolderNode>
    ) {
        val trackCount: Int get() = tracks.size + children.sumOf { it.trackCount }
    }

    private const val UNKNOWN_ALBUM = "Unknown album"
    private const val UNKNOWN_ARTIST = "Unknown artist"

    /** Albums, alphabetical by album and then by artist, each with a cover taken from its tracks. */
    fun albums(tracks: List<Track>): List<AlbumGroup> =
        tracks
            .groupBy { albumKey(it) }
            .map { (key, albumTracks) ->
                val first = albumTracks.first()
                AlbumGroup(
                    key = key,
                    album = first.album.ifBlank { UNKNOWN_ALBUM },
                    artist = first.artist.ifBlank { UNKNOWN_ARTIST },
                    coverUri = albumTracks.firstNotNullOfOrNull { it.albumArtUri },
                    tracks = albumTracks.sortedWith(
                        compareBy(String.CASE_INSENSITIVE_ORDER) { track: Track -> track.title }
                    )
                )
            }
            .sortedWith(
                compareBy(String.CASE_INSENSITIVE_ORDER) { album: AlbumGroup -> album.album }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { album: AlbumGroup -> album.artist }
            )

    /** Artists, each holding their albums, so tapping an artist can open those albums. */
    fun artists(tracks: List<Track>): List<ArtistGroup> =
        albums(tracks)
            .groupBy { it.artist }
            .map { (artist, albums) ->
                ArtistGroup(
                    artist = artist,
                    albums = albums.sortedWith(
                        compareBy(String.CASE_INSENSITIVE_ORDER) { album: AlbumGroup -> album.album }
                    ),
                    trackCount = albums.sumOf { it.trackCount }
                )
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { artist: ArtistGroup -> artist.artist })

    /**
     * The folders the tracks actually sit in, as a tree.
     *
     * The roots are the highest folders that hold tracks, which for this library are the folders he
     * chose to scan: a scan only ever sees inside those, so the tree is his choice, not a guess at
     * the whole storage.
     */
    fun folders(tracks: List<Track>): List<FolderNode> {
        val byFolder = tracks.groupBy { folderOf(it) }
        // Every folder a track sits in, plus the folders above it, so a level with no tracks of its
        // own (Music, when everything is one level down) still appears in the tree.
        val allPaths = sortedSetOf<String>()
        for (track in tracks) {
            var path = folderOf(track)
            while (path.isNotEmpty()) {
                allPaths.add(path)
                path = parentOf(path)
            }
        }
        fun node(path: String): FolderNode {
            val direct = byFolder[path].orEmpty()
            val children = allPaths
                .filter { it.isNotEmpty() && parentOf(it) == path }
                .sorted()
                .map { node(it) }
            return FolderNode(
                path = path,
                name = if (path.isEmpty()) "Library" else path.substringAfterLast('/'),
                tracks = direct.sortedWith(
                    compareBy(String.CASE_INSENSITIVE_ORDER) { track: Track -> track.title }
                ),
                children = children
            )
        }
        return allPaths
            .filter { parentOf(it) !in allPaths }
            .sorted()
            .map { node(it) }
    }

    /** The folder a track sits in, taken from the path the scan recorded for it. */
    fun folderOf(track: Track): String {
        val relative = track.relativePath.trim().trim('/')
        if (relative.isNotEmpty()) return relative
        val path = track.filePath.substringBeforeLast('/', "")
        return path.trim('/')
    }

    private fun parentOf(path: String): String = path.substringBeforeLast('/', "")

    private fun albumKey(track: Track): String =
        (track.album.ifBlank { UNKNOWN_ALBUM }) + "|" + (track.artist.ifBlank { UNKNOWN_ARTIST })
}
