package com.fadili.autocare.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Update
import androidx.room.Delete
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

import com.fadili.autocare.data.local.entity.DrivingSessionEntity

@Dao
interface DrivingSessionDao {

    @Insert
    suspend fun insert(
        session: DrivingSessionEntity
    ): Long

    @Update
    suspend fun update(
        session: DrivingSessionEntity
    )

    @Delete
    suspend fun delete(
        session: DrivingSessionEntity
    )

    @Query(
        """
        SELECT * FROM driving_sessions
        WHERE vehicleId = :vehicleId
        ORDER BY startTime DESC
        """
    )
    fun observeVehicleSessions(
        vehicleId: Long
    ): Flow<List<DrivingSessionEntity>>

    @Query(
        """
        SELECT * FROM driving_sessions
        WHERE sessionId = :sessionId
        LIMIT 1
        """
    )
    suspend fun getSessionById(
        sessionId: Long
    ): DrivingSessionEntity?

    @Query(
        """
        SELECT * FROM driving_sessions
        WHERE vehicleId = :vehicleId
        AND endTime IS NULL
        ORDER BY startTime DESC
        LIMIT 1
        """
    )
    suspend fun getActiveSession(
        vehicleId: Long
    ): DrivingSessionEntity?

    @Query(
        """
        SELECT COALESCE(SUM(distanceKm), 0.0)
        FROM driving_sessions
        WHERE vehicleId = :vehicleId
        AND startTime >= :fromTime
        AND startTime < :toTime
        AND endTime IS NOT NULL
        """
    )
    fun observeDistanceForPeriod(
        vehicleId: Long,
        fromTime: Long,
        toTime: Long
    ): Flow<Double>
}
