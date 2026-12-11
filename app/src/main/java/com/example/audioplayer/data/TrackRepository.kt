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
    suspend fun deleteTrack(id: Long)
    suspend fun setFavorite(id: Long, favorite: Boolean)
    fun getFavoriteTracks(): Flow<List<TrackEntity>>
    fun searchTracks(query: String): Flow<List<TrackEntity>>
}

class TrackRepositoryImpl(private val trackDao: TrackDao) : TrackRepository {
    override fun getAllTracks(): Flow<List<TrackEntity>> = trackDao.getAllTracks()
    override suspend fun getAllTracksOnce(): List<TrackEntity> = trackDao.getAllTracksOnce()
    override suspend fun getTrackById(id: Long): TrackEntity? = trackDao.getTrackById(id)
    override suspend fun insertTrack(track: TrackEntity): Long = trackDao.insertTrack(track)
    override suspend fun insertTracks(tracks: List<TrackEntity>): List<Long> = trackDao.insertTracks(tracks)

    /**
     * Replaces the stored library with a fresh scan, keeping the favourite flag of any track that
     * is still on the device.
     */
    override suspend fun replaceAllTracks(tracks: List<TrackEntity>) {
        val favourites = trackDao.getAllTracksOnce().filter { it.isFavorite }.map { it.filePath }.toSet()
        trackDao.clearAllTracks()
        trackDao.insertTracks(tracks.map { if (it.filePath in favourites) it.copy(isFavorite = true) else it })
    }

    override suspend fun deleteTrack(id: Long) = trackDao.deleteTrack(id)
    override suspend fun setFavorite(id: Long, favorite: Boolean) = trackDao.setFavorite(id, favorite)
    override fun getFavoriteTracks(): Flow<List<TrackEntity>> = trackDao.getFavoriteTracks()
    override fun searchTracks(query: String): Flow<List<TrackEntity>> = trackDao.searchTracks(query)
}
