package com.fadili.autocare.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

import com.fadili.autocare.data.local.entity.DrivingRoutePointEntity

@Dao
interface DrivingRoutePointDao {

    @Insert
    suspend fun insert(
        point: DrivingRoutePointEntity
    ): Long

    @Insert
    suspend fun insertAll(
        points: List<DrivingRoutePointEntity>
    )

    @Query(
        """
        SELECT * FROM driving_route_points
        WHERE sessionId = :sessionId
        ORDER BY timestamp ASC
        """
    )
    fun observeRoutePoints(
        sessionId: Long
    ): Flow<List<DrivingRoutePointEntity>>

    @Query(
        """
        SELECT * FROM driving_route_points
        WHERE sessionId = :sessionId
        ORDER BY timestamp DESC, pointId DESC
        LIMIT 1
        """
    )
    suspend fun getLatestPoint(
        sessionId: Long
    ): DrivingRoutePointEntity?

    @Query(
        """
        DELETE FROM driving_route_points
        WHERE sessionId = :sessionId
        """
    )
    suspend fun deleteSessionPoints(
        sessionId: Long
    )
}
