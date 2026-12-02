package com.fadili.autocare.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "maintenance_records",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["vehicleId"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MaintenancePlanEntity::class,
            parentColumns = ["planId"],
            childColumns = ["planId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("vehicleId"),
        Index("planId"),
        Index("category"),
        Index("serviceDate")
    ]
)
data class MaintenanceRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val recordId: Long = 0,

    val vehicleId: Long,

    val planId: Long? = null,

    val category: String,

    val title: String,

    val serviceDate: Long,

    val mileage: Int? = null,

    val costCents: Long = 0,

    val notes: String? = null,

    val detailsJson: String? = null
)
