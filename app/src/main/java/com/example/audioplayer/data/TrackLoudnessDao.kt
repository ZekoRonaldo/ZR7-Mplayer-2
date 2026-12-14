package com.example.audioplayer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface TrackLoudnessDao {

    @Query("SELECT * FROM track_loudness")
    suspend fun getAllOnce(): List<TrackLoudnessEntity>

    @Query("SELECT * FROM track_loudness WHERE path = :path")
    suspend fun forPath(path: String): TrackLoudnessEntity?

    @Query("SELECT COUNT(*) FROM track_loudness")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TrackLoudnessEntity)

    @Query("DELETE FROM track_loudness")
    suspend fun clear()
}
