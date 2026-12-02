package com.fadili.autocare.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "fuel_records",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["vehicleId"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("vehicleId"),
        Index("filledAt")
    ]
)
data class FuelRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val fuelId: Long = 0,

    val vehicleId: Long,

    val filledAt: Long,

    val litres: Double,

    val totalCostCents: Long,

    val odometerKm: Int,  //subjected to delete since it may not be very efficient for user to track the odometer

    val fullTank: Boolean,

    val fuelType: String? = null,

    val notes: String? = null
)
