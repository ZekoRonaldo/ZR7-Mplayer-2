package com.example.audioplayer.data


import androidx.room.*
import kotlinx.coroutines.flow.Flow


@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun getAllPlaylists(): Flow<List<PlaylistEntity>>


    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun getPlaylistById(id: Long): PlaylistEntity?


    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long


    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylists(playlists: List<PlaylistEntity>): List<Long>


    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)


    @Query("UPDATE playlists SET name = :name, coverArtUri = :coverArtUri WHERE id = :id")
    suspend fun updatePlaylist(id: Long, name: String, coverArtUri: String?)


    @Query("""
        SELECT t.*
        FROM playlist_track AS pt
        INNER JOIN tracks AS t ON t.id = pt.trackId
        WHERE pt.playlistId = :playlistId
        ORDER BY pt.position ASC
    """)
    fun getTracksForPlaylist(playlistId: Long): Flow<List<TrackEntity>>


    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTrack(crossRef: PlaylistTrackCrossRef)


    @Query("DELETE FROM playlist_track WHERE playlistId = :playlistId")
    suspend fun clearPlaylistTracks(playlistId: Long)


    /** The playlist's rows in order, used to renumber positions after a move or a removal. */
    @Query("SELECT * FROM playlist_track WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getPlaylistTrackRefs(playlistId: Long): List<PlaylistTrackCrossRef>


    @Query("DELETE FROM playlist_track WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long)


    @Query("UPDATE playlist_track SET position = :position WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun updateTrackPosition(playlistId: Long, trackId: Long, position: Int)
}
