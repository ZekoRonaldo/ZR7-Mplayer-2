package com.example.audioplayer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackOverrideDao {

    @Query("SELECT * FROM track_overrides")
    fun getAll(): Flow<List<TrackOverrideEntity>>

    @Query("SELECT * FROM track_overrides")
    suspend fun getAllOnce(): List<TrackOverrideEntity>

    /**
     * Writes one correction.
     *
     * REPLACE is safe here and only here: this table has no foreign keys, so nothing cascades and
     * the only row replaced is the one with the same path and field.
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(override: TrackOverrideEntity)

    @Query("DELETE FROM track_overrides WHERE path = :path AND field = :field")
    suspend fun delete(path: String, field: String)

    @Query("DELETE FROM track_overrides")
    suspend fun clearAll()
}
