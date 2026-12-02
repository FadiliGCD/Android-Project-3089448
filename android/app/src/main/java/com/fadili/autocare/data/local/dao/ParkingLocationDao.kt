package com.fadili.autocare.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Update
import androidx.room.Delete
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

import com.fadili.autocare.data.local.entity.ParkingLocationEntity

@Dao
interface ParkingLocationDao {

    @Insert
    suspend fun insert(
        location: ParkingLocationEntity
    ): Long

    @Update
    suspend fun update(
        location: ParkingLocationEntity
    )

    @Delete
    suspend fun delete(
        location: ParkingLocationEntity
    )

    @Query(
        """
        SELECT * FROM parking_locations
        WHERE vehicleId = :vehicleId
        ORDER BY savedAt DESC, parkingId DESC
        LIMIT 1
        """
    )
    fun observeLatestParkingLocation(
        vehicleId: Long
    ): Flow<ParkingLocationEntity?>

    @Query(
        """
        SELECT * FROM parking_locations
        WHERE vehicleId = :vehicleId
        ORDER BY savedAt DESC, parkingId DESC
        """
    )
    fun observeParkingHistory(
        vehicleId: Long
    ): Flow<List<ParkingLocationEntity>>

    @Query(
        """
        DELETE FROM parking_locations
        WHERE vehicleId = :vehicleId
        """
    )
    suspend fun deleteVehicleParkingHistory(
        vehicleId: Long
    )
}
