package com.example.audioplayer.domain

import java.text.Normalizer

/**
 * One search over the whole library: tracks, albums, artists, folders and playlists.
 *
 * Search used to reach the list he was looking at and his playlists, which meant an album he could
 * see on the Browse screen was invisible to the search box. This is the one place matching happens,
 * so a folder and a track with the same name are both found. It changes nothing about how the
 * library list sorts or filters when the box is empty: an empty query returns nothing here.
 *
 * Matching ignores case and ignores diacritics. The Arabic harakat and the accents in a Latin name
 * are stripped on both sides, so a name typed without its marks finds the track that carries them,
 * and "Nour El Aïn" is found by "nour el ain".
 *
 * The cost is honest: every candidate string is normalised on each call, which is fine for the
 * thousands of tracks this library holds. If a search ever feels slow on a very large library, the
 * fix is to normalise the library once into an index rather than change what matches.
 */
object LibrarySearch {

    /** How many of each kind a search shows, so one letter cannot flood the screen. */
    const val PER_GROUP_LIMIT = 8

    /** A playlist by id and name, so the search does not need the database row. */
    data class Named(val id: Long, val name: String)

    data class Results(
        val tracks: List<Track> = emptyList(),
        val albums: List<LibraryBrowse.AlbumGroup> = emptyList(),
        val artists: List<LibraryBrowse.ArtistGroup> = emptyList(),
        val folders: List<LibraryBrowse.FolderNode> = emptyList(),
        val playlists: List<Named> = emptyList()
    ) {
        val isEmpty: Boolean
            get() = tracks.isEmpty() && albums.isEmpty() && artists.isEmpty() &&
                folders.isEmpty() && playlists.isEmpty()

        val total: Int
            get() = tracks.size + albums.size + artists.size + folders.size + playlists.size
    }

    fun search(
        query: String,
        tracks: List<Track>,
        playlists: List<Named>,
        limit: Int = PER_GROUP_LIMIT
    ): Results {
        val wanted = normalize(query)
        if (wanted.isEmpty()) return Results()

        val matchedTracks = tracks
            .filter {
                contains(it.title, wanted) || contains(it.artist, wanted) || contains(it.album, wanted)
            }
            .take(limit)

        val matchedAlbums = LibraryBrowse.albums(tracks)
            .filter { contains(it.album, wanted) || contains(it.artist, wanted) }
            .take(limit)

        val matchedArtists = LibraryBrowse.artists(tracks)
            .filter { contains(it.artist, wanted) }
            .take(limit)

        val matchedFolders = allFolders(LibraryBrowse.folders(tracks))
            .filter { it.path.isNotEmpty() && contains(it.name, wanted) }
            .take(limit)

        val matchedPlaylists = playlists
            .filter { contains(it.name, wanted) }
            .take(limit)

        return Results(matchedTracks, matchedAlbums, matchedArtists, matchedFolders, matchedPlaylists)
    }

    /** Every folder in the tree, so a folder two levels down is found by its own name. */
    fun allFolders(nodes: List<LibraryBrowse.FolderNode>): List<LibraryBrowse.FolderNode> =
        nodes.flatMap { node -> listOf(node) + allFolders(node.children) }

    /** Lower case, accents and harakat removed, runs of space collapsed. */
    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.trim().lowercase(), Normalizer.Form.NFD)
        val withoutMarks = buildString {
            decomposed.forEach { character ->
                val type = Character.getType(character)
                if (type != Character.NON_SPACING_MARK.toInt() &&
                    type != Character.COMBINING_SPACING_MARK.toInt()
                ) {
                    append(character)
                }
            }
        }
        return withoutMarks.replace(Regex("\\s+"), " ").trim()
    }

    private fun contains(value: String, wanted: String): Boolean = normalize(value).contains(wanted)
}
