package com.fadili.autocare.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "maintenance_plans",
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
        Index("dueDate")
    ]
)
data class MaintenancePlanEntity(
    @PrimaryKey(autoGenerate = true)
    val planId: Long = 0,

    val vehicleId: Long,

    val category: String,

    val title: String,

    val dueDate: Long? = null,

    val dueMileage: Int? = null,

    val status: String = "UPCOMING",

    val notes: String? = null
)
