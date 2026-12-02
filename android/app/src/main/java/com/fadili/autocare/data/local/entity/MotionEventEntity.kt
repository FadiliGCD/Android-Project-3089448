package com.fadili.autocare.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "motion_events",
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
data class MotionEventEntity(

    @PrimaryKey(autoGenerate = true)
    val eventId: Long = 0,

    val sessionId: Long,

    // e.g. HARD_BRAKING or RAPID_ACCELERATION
    val eventType: String,

    // Acceleration measurement in m/s²
    val acceleration: Double,

    // Unix timestamp in milliseconds
    val timestamp: Long
)
