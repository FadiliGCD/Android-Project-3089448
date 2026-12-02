package com.fadili.autocare.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.fadili.autocare.data.local.entity.FuelRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FuelRecordDao {

    @Insert
    suspend fun insert(
        record: FuelRecordEntity
    ): Long

    @Update
    suspend fun update(
        record: FuelRecordEntity
    )

    @Query("""
        SELECT * FROM fuel_records
        WHERE vehicleId = :vehicleId
        ORDER BY filledAt DESC
    """)
    fun observeVehicleFuelRecords(
        vehicleId: Long
    ): Flow<List<FuelRecordEntity>>

    @Query("""
        SELECT COALESCE(SUM(totalCostCents), 0)
        FROM fuel_records
        WHERE vehicleId = :vehicleId
        AND filledAt >= :startTime
        AND filledAt < :endTime
    """)
    fun observeFuelSpending(
        vehicleId: Long,
        startTime: Long,
        endTime: Long
    ): Flow<Long>

    @Query("""
        SELECT COALESCE(SUM(litres), 0.0)
        FROM fuel_records
        WHERE vehicleId = :vehicleId
        AND filledAt >= :startTime
        AND filledAt < :endTime
    """)
    fun observeFuelLitres(
        vehicleId: Long,
        startTime: Long,
        endTime: Long
    ): Flow<Double>

    @Query("""
        DELETE FROM fuel_records
        WHERE fuelId = :fuelId
    """)
    suspend fun deleteById(
        fuelId: Long
    )
}
