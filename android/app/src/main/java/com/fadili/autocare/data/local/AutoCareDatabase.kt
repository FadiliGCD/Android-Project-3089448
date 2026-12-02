
package com.fadili.autocare.data.local

import android.content.Context

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import com.fadili.autocare.data.local.entity.*
import com.fadili.autocare.data.local.dao.*

@Database(
    entities = [
        // User and Vehicle
        UserProfileEntity::class,
        VehicleEntity::class,

        // Maintenance and Fuel
        MaintenanceRecordEntity::class,
        MaintenancePlanEntity::class,
        FuelRecordEntity::class,

        // Driving Mode
        DrivingSessionEntity::class,
        MotionEventEntity::class,
        DrivingRoutePointEntity::class,

        // Find My Car
        ParkingLocationEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AutoCareDatabase : RoomDatabase() {

    // User and Vehicle
    abstract fun userProfileDao(): UserProfileDao
    abstract fun vehicleDao(): VehicleDao

    // Maintenance and Fuel
    abstract fun maintenanceRecordDao(): MaintenanceRecordDao
    abstract fun maintenancePlanDao(): MaintenancePlanDao
    abstract fun fuelRecordDao(): FuelRecordDao

    // Driving Mode
    abstract fun drivingSessionDao(): DrivingSessionDao
    abstract fun motionEventDao(): MotionEventDao
    abstract fun drivingRoutePointDao(): DrivingRoutePointDao

    // Find My Car
    abstract fun parkingLocationDao(): ParkingLocationDao

    companion object {

        @Volatile
        private var INSTANCE: AutoCareDatabase? = null

        fun getDatabase(context: Context): AutoCareDatabase {

            return INSTANCE ?: synchronized(this) {

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AutoCareDatabase::class.java,
                    "autocare_database"
                )
                    .build()

                INSTANCE = instance
                instance
            }
        }
    }
}
