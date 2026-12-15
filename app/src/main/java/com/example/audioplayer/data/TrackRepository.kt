package com.example.audioplayer.data

import com.example.audioplayer.domain.Track
import kotlinx.coroutines.flow.Flow

interface TrackRepository {
    fun getAllTracks(): Flow<List<TrackEntity>>
    suspend fun getAllTracksOnce(): List<TrackEntity>
    suspend fun getTrackById(id: Long): TrackEntity?
    suspend fun insertTrack(track: TrackEntity): Long
    suspend fun insertTracks(tracks: List<TrackEntity>): List<Long>
    suspend fun replaceAllTracks(tracks: List<TrackEntity>)

    /**
     * Applies a scan to the stored library.
     *
     * Nothing is ever removed here, whichever way [prune] goes: a track the scan did not see stays
     * exactly where it was and is marked as missing by the caller. [prune] still decides whether the
     * size guard in [LibraryMergePolicy] applies, which is what refuses a scan that saw far less
     * than the library holds.
     */
    suspend fun mergeTracks(scanned: List<TrackEntity>, prune: Boolean): MergePlan
    suspend fun deleteTrack(id: Long)
    suspend fun setFavorite(id: Long, favorite: Boolean)

    /** Keeps his rating for one track, 0 for unrated. */
    suspend fun setRating(id: Long, rating: Int)

    /** Points a stored track at a file that is somewhere else now, keeping its id and history. */
    suspend fun repathTrack(id: Long, path: String, volumeName: String, relativePath: String)

    /** Carries one stored row's favourite flag and play history onto another. */
    suspend fun carryOver(fromId: Long, toId: Long)
    fun getFavoriteTracks(): Flow<List<TrackEntity>>
    fun searchTracks(query: String): Flow<List<TrackEntity>>

    /** Counts one play of a track, and remembers when. */
    suspend fun recordPlay(id: Long, at: Long)

    /** Forgets the play counts and last-played times, leaving the tracks in place. */
    suspend fun clearPlayHistory()

    fun getRecentlyPlayed(limit: Int = 50): Flow<List<TrackEntity>>

    fun getMostPlayed(limit: Int = 50): Flow<List<TrackEntity>>
}

class TrackRepositoryImpl(private val trackDao: TrackDao) : TrackRepository {
    override fun getAllTracks(): Flow<List<TrackEntity>> = trackDao.getAllTracks()
    override suspend fun getAllTracksOnce(): List<TrackEntity> = trackDao.getAllTracksOnce()
    override suspend fun getTrackById(id: Long): TrackEntity? = trackDao.getTrackById(id)
    override suspend fun insertTrack(track: TrackEntity): Long = trackDao.insertTrack(track)
    override suspend fun insertTracks(tracks: List<TrackEntity>): List<Long> = trackDao.insertTracks(tracks)

    /**
     * Merges a fresh scan into the stored library with the guard in force.
     *
     * Tracks the scan still sees are updated in place, so their favourite flag and their playlist
     * entries survive. Tracks it no longer sees are kept, not removed. This used to clear the table
     * and re-insert, which deleted every row and, through the cascade, every playlist entry with it.
     */
    override suspend fun replaceAllTracks(tracks: List<TrackEntity>) {
        mergeTracks(tracks, prune = true)
    }

    override suspend fun mergeTracks(scanned: List<TrackEntity>, prune: Boolean): MergePlan {
        val existing = trackDao.getAllTracksOnce()
        val plan = LibraryMergePolicy.plan(existing, scanned, prune)
        if (plan.refused) return plan
        val storedIds = existing.associate { it.filePath to it.id }
        val (stored, fresh) = plan.toInsert.partition { storedIds.containsKey(it.filePath) }
        // Rows that are already there are updated, never re-inserted: an insert with REPLACE would
        // delete the row first, and the cascade would take the track's playlist entries with it.
        if (stored.isNotEmpty()) trackDao.updateTracks(stored)
        if (fresh.isNotEmpty()) trackDao.insertTracks(fresh)
        return plan
    }

    override suspend fun deleteTrack(id: Long) = trackDao.deleteTrack(id)
    override suspend fun setFavorite(id: Long, favorite: Boolean) = trackDao.setFavorite(id, favorite)

    override suspend fun setRating(id: Long, rating: Int) = trackDao.setRating(id, rating)
    override suspend fun repathTrack(id: Long, path: String, volumeName: String, relativePath: String) =
        trackDao.repath(id, path, volumeName, relativePath)
    override suspend fun carryOver(fromId: Long, toId: Long) = trackDao.carryOver(fromId, toId)
    override fun getFavoriteTracks(): Flow<List<TrackEntity>> = trackDao.getFavoriteTracks()
    override fun searchTracks(query: String): Flow<List<TrackEntity>> = trackDao.searchTracks(query)

    override suspend fun recordPlay(id: Long, at: Long) = trackDao.recordPlay(id, at)
    override suspend fun clearPlayHistory() = trackDao.clearPlayHistory()
    override fun getRecentlyPlayed(limit: Int): Flow<List<TrackEntity>> =
        trackDao.getRecentlyPlayed(limit)
    override fun getMostPlayed(limit: Int): Flow<List<TrackEntity>> = trackDao.getMostPlayed(limit)
}
