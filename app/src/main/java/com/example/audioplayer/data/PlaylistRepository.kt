package com.example.audioplayer.data


import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map


interface PlaylistRepository {
    fun getAllPlaylists(): Flow<List<PlaylistEntity>>
    suspend fun getPlaylistById(id: Long): PlaylistEntity?
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long
    suspend fun insertPlaylists(playlists: List<PlaylistEntity>): List<Long>
    suspend fun deletePlaylist(id: Long)
    suspend fun updatePlaylist(id: Long, name: String, coverArtUri: String?)
    fun getTracksForPlaylist(playlistId: Long): Flow<List<TrackEntity>>

    /**
     * Song counts for every playlist, keyed by playlist id, as one map.
     *
     * Empty by default so a test fake that has no opinion about counts does not have to implement
     * it; the real repository reads them from one grouped query.
     */
    fun getTrackCounts(): Flow<Map<Long, Int>> = flowOf(emptyMap())
    suspend fun insertPlaylistTrack(crossRef: PlaylistTrackCrossRef)
    suspend fun clearPlaylistTracks(playlistId: Long)
    suspend fun getPlaylistTrackRefs(playlistId: Long): List<PlaylistTrackCrossRef>
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long)
    suspend fun updateTrackPosition(playlistId: Long, trackId: Long, position: Int)

    /**
     * Moves every playlist entry that points at one track onto another, keeping its place.
     *
     * The entries are copied first and the old ones dropped after, so a playlist that holds both
     * tracks keeps one entry rather than losing both.
     */
    suspend fun moveTrackReferences(fromTrackId: Long, toTrackId: Long)
}


class PlaylistRepositoryImpl(private val playlistDao: PlaylistDao) : PlaylistRepository {
    override fun getAllPlaylists(): Flow<List<PlaylistEntity>> = playlistDao.getAllPlaylists()
    override suspend fun getPlaylistById(id: Long): PlaylistEntity? = playlistDao.getPlaylistById(id)
    override suspend fun insertPlaylist(playlist: PlaylistEntity): Long = playlistDao.insertPlaylist(playlist)
    override suspend fun insertPlaylists(playlists: List<PlaylistEntity>): List<Long> = playlistDao.insertPlaylists(playlists)
    override suspend fun deletePlaylist(id: Long) = playlistDao.deletePlaylist(id)
    override suspend fun updatePlaylist(id: Long, name: String, coverArtUri: String?) = playlistDao.updatePlaylist(id, name, coverArtUri)
    override fun getTracksForPlaylist(playlistId: Long): Flow<List<TrackEntity>> = playlistDao.getTracksForPlaylist(playlistId)

    override fun getTrackCounts(): Flow<Map<Long, Int>> =
        playlistDao.getTrackCounts().map { rows -> rows.associate { it.playlistId to it.songCount } }
    override suspend fun insertPlaylistTrack(crossRef: PlaylistTrackCrossRef) = playlistDao.insertPlaylistTrack(crossRef)
    override suspend fun clearPlaylistTracks(playlistId: Long) = playlistDao.clearPlaylistTracks(playlistId)
    override suspend fun getPlaylistTrackRefs(playlistId: Long): List<PlaylistTrackCrossRef> = playlistDao.getPlaylistTrackRefs(playlistId)
    override suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) = playlistDao.removeTrackFromPlaylist(playlistId, trackId)
    override suspend fun updateTrackPosition(playlistId: Long, trackId: Long, position: Int) = playlistDao.updateTrackPosition(playlistId, trackId, position)

    override suspend fun moveTrackReferences(fromTrackId: Long, toTrackId: Long) {
        playlistDao.copyTrackReferences(fromTrackId, toTrackId)
        playlistDao.deleteTrackReferences(fromTrackId)
    }
}
