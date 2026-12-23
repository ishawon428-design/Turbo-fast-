package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BatteryDao {

    @Query("SELECT * FROM charging_sessions ORDER BY startTimeMs DESC LIMIT 100")
    fun observeSessions(): Flow<List<ChargingSessionEntity>>

    @Query("SELECT * FROM charging_sessions WHERE isComplete = 0 ORDER BY startTimeMs DESC LIMIT 1")
    suspend fun getActiveSession(): ChargingSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ChargingSessionEntity): Long

    @Update
    suspend fun updateSession(session: ChargingSessionEntity)

    @Query("DELETE FROM charging_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: Long)

    @Query("DELETE FROM charging_sessions")
    suspend fun clearAllSessions()

    @Query("SELECT * FROM battery_samples ORDER BY timestampMs DESC LIMIT 240")
    fun observeRecentSamples(): Flow<List<BatterySampleEntity>>

    @Query("SELECT * FROM battery_samples WHERE timestampMs >= :sinceMs ORDER BY timestampMs ASC")
    fun observeSamplesSince(sinceMs: Long): Flow<List<BatterySampleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSample(sample: BatterySampleEntity): Long

    @Query("DELETE FROM battery_samples WHERE timestampMs < :olderThanMs")
    suspend fun pruneSamplesOlderThan(olderThanMs: Long)

    @Query("DELETE FROM battery_samples")
    suspend fun clearAllSamples()
}
