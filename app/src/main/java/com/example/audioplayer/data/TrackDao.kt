package com.example.audioplayer.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY dateAdded DESC")
    fun getAllTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks")
    suspend fun getAllTracksOnce(): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun getTrackById(id: Long): TrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrack(track: TrackEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<TrackEntity>): List<Long>

    /**
     * Updates rows that are already stored, in place.
     *
     * Not an insert with REPLACE: SQLite implements REPLACE as a delete followed by an insert, and
     * the delete cascades into playlist_track, which silently emptied playlists on every scan.
     */
    @Update
    suspend fun updateTracks(tracks: List<TrackEntity>)

    @Query("DELETE FROM tracks")
    suspend fun clearAllTracks()

    @Query("DELETE FROM tracks WHERE id = :id")
    suspend fun deleteTrack(id: Long)

    @Query("UPDATE tracks SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("SELECT * FROM tracks WHERE isFavorite = 1 ORDER BY dateAdded DESC")
    fun getFavoriteTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE title LIKE :query OR artist LIKE :query ORDER BY dateAdded DESC")
    fun searchTracks(query: String): Flow<List<TrackEntity>>

    /**
     * Counts one play.
     *
     * A single UPDATE, so the playback path never waits on a read first and two plays arriving at
     * once cannot lose a count.
     */
    @Query("UPDATE tracks SET playCount = playCount + 1, lastPlayedAt = :at WHERE id = :id")
    suspend fun recordPlay(id: Long, at: Long)

    /** Forgets the history without touching the tracks themselves. */
    @Query("UPDATE tracks SET playCount = 0, lastPlayedAt = 0")
    suspend fun clearPlayHistory()

    @Query("SELECT * FROM tracks WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT :limit")
    fun getRecentlyPlayed(limit: Int): Flow<List<TrackEntity>>

    @Query(
        "SELECT * FROM tracks WHERE playCount > 0 " +
            "ORDER BY playCount DESC, lastPlayedAt DESC LIMIT :limit"
    )
    fun getMostPlayed(limit: Int): Flow<List<TrackEntity>>
}
