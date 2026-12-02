package com.fadili.autocare.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "driving_route_points",
    foreignKeys = [
        ForeignKey(
            entity = DrivingSessionEntity::class,
            parentColumns = ["sessionId"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("sessionId"),
        Index("timestamp")
    ]
)
data class DrivingRoutePointEntity(

    @PrimaryKey(autoGenerate = true)
    val pointId: Long = 0,

    val sessionId: Long,

    val latitude: Double,

    val longitude: Double,

    val timestamp: Long
)
