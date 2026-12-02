package com.fadili.autocare.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "parking_locations",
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
        Index("savedAt")
    ]
)
data class ParkingLocationEntity(

    @PrimaryKey(autoGenerate = true)
    val parkingId: Long = 0,

    val vehicleId: Long,

    val latitude: Double,

    val longitude: Double,

    // GPS accuracy in metres
    val accuracyMetres: Float? = null,

    val savedAt: Long
)
