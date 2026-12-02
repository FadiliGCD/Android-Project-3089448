package com.fadili.autocare.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Update
import androidx.room.Delete
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

import com.fadili.autocare.data.local.entity.MotionEventEntity

@Dao
interface MotionEventDao {

    @Insert
    suspend fun insert(
        event: MotionEventEntity
    ): Long

    @Insert
    suspend fun insertAll(
        events: List<MotionEventEntity>
    )

    @Update
    suspend fun update(
        event: MotionEventEntity
    )

    @Delete
    suspend fun delete(
        event: MotionEventEntity
    )

    @Query(
        """
        SELECT * FROM motion_events
        WHERE sessionId = :sessionId
        ORDER BY timestamp ASC
        """
    )
    fun observeSessionEvents(
        sessionId: Long
    ): Flow<List<MotionEventEntity>>

    @Query(
        """
        SELECT COUNT(*)
        FROM motion_events
        WHERE sessionId = :sessionId
        AND eventType = :eventType
        """
    )
    fun observeEventCount(
        sessionId: Long,
        eventType: String
    ): Flow<Int>
}
