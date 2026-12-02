package com.fadili.autocare.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.fadili.autocare.data.local.entity.MaintenancePlanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MaintenancePlanDao {

    @Insert
    suspend fun insert(
        plan: MaintenancePlanEntity
    ): Long

    @Update
    suspend fun update(
        plan: MaintenancePlanEntity
    )

    @Query("""
        SELECT * FROM maintenance_plans
        WHERE vehicleId = :vehicleId
        ORDER BY dueDate ASC
    """)
    fun observeVehiclePlans(
        vehicleId: Long
    ): Flow<List<MaintenancePlanEntity>>

    @Query("""
        SELECT * FROM maintenance_plans
        WHERE vehicleId = :vehicleId
        AND status = 'UPCOMING'
        ORDER BY dueDate ASC
    """)
    fun observeUpcomingPlans(
        vehicleId: Long
    ): Flow<List<MaintenancePlanEntity>>

    @Query("""
        SELECT * FROM maintenance_plans
        WHERE planId = :planId
        LIMIT 1
    """)
    suspend fun getById(
        planId: Long
    ): MaintenancePlanEntity?

    @Query("""
        DELETE FROM maintenance_plans
        WHERE planId = :planId
    """)
    suspend fun deleteById(
        planId: Long
    )
}
