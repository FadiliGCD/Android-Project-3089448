package com.fadili.autocare.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "driving_sessions",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["vehicleId"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )],
        indices = [
        Index("vehicleId"),
        Index("startTime")
        ]
)

data class DrivingSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val sessionId: Long = 0,
    
    val vehicleId: Long,
    
    val startTime: Long,
    
    val endTime: Long? = null,
    
    val distanceKm: Double = 0.0,
    
    val durationSeconds: Long = 0,
    
    val maxSpeedKmh: Double? = null,
)

