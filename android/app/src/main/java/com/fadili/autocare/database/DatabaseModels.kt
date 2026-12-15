//data class object for the 9 DB tables
package com.fadili.autocare.database

data class UserProfile(
    val userId: Long,
    val fullName: String,
    val email: String? = null,
    val phone: String? = null
)

data class Vehicle(
    val vehicleId: Long,
    val userId: Long,
    val make: String,
    val model: String,
    val year: Int,
    val registration: String,
    val mileage: Int
)

data class FuelRecord(
    val fuelId: Long,
    val vehicleId: Long,
    val filledAt: Long,
    val litres: Double,
    val totalCostCents: Long,
    val odometerKm: Int,
    val fullTank: Boolean,
    val fuelType: String?,
    val notes: String?
)

data class MaintenanceRecord(
    val recordId: Long,
    val vehicleId: Long,
    val planId: Long?,
    val category: String,
    val title: String,
    val serviceDate: Long,
    val mileage: Int?,
    val costCents: Long,
    val notes: String?,
    val detailsJson: String?
)

data class MaintenancePlan(
    val planId: Long,
    val vehicleId: Long,
    val category: String,
    val title: String,
    val dueDate: Long?,
    val dueMileage: Int?,
    val status: String,
    val notes: String?
)

data class DrivingSession(
    val sessionId: Long,
    val vehicleId: Long,
    val startTime: Long,
    val endTime: Long?,
    val distanceKm: Double,
    val durationSeconds: Long,
    val maxSpeedKmh: Double?
)

data class MotionEvent(
    val eventId: Long,
    val sessionId: Long,
    val eventType: String,
    val acceleration: Double,
    val timestamp: Long
)

data class DrivingRoutePoint(
    val pointId: Long,
    val sessionId: Long,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long
)

data class ParkingLocation(
    val parkingId: Long,
    val vehicleId: Long,
    val latitude: Double,
    val longitude: Double,
    val accuracyMetres: Float?,
    val savedAt: Long
)


/*to remember: 
 * val : read only
 * ? : can hold null value
 */