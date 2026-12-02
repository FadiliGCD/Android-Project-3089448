
package com.fadili.autocare.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.fadili.autocare.data.local.entity.MaintenanceRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MaintenanceRecordDao {

    @Insert
    //add maintenance record
    suspend fun insert(
        record: MaintenanceRecordEntity
    ): Long

    @Update
    // update the record
    suspend fun update(
        record: MaintenanceRecordEntity
    )

    @Query("""
        SELECT * FROM maintenance_records
        WHERE vehicleId = :vehicleId
        ORDER BY serviceDate DESC
    """)
    //list records*************************************
    fun observeVehicleRecords(
        vehicleId: Long
    ): Flow<List<MaintenanceRecordEntity>>

    @Query("""
        SELECT * FROM maintenance_records
        WHERE vehicleId = :vehicleId
        AND category = :category
        ORDER BY serviceDate DESC
    """)
    fun observeByCategory(
        vehicleId: Long,
        category: String
    ): Flow<List<MaintenanceRecordEntity>>

    @Query("""
        SELECT * FROM maintenance_records
        WHERE recordId = :recordId
        LIMIT 1
    """)
    suspend fun getById(
        recordId: Long
    ): MaintenanceRecordEntity?

    @Query("""
        DELETE FROM maintenance_records
        WHERE recordId = :recordId
    """)
    suspend fun deleteById(
        recordId: Long
    )
}
