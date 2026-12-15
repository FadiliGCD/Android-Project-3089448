package com.fadili.autocare.ui.dashboard

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fadili.autocare.database.DatabaseHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// DASHBOARD DATA CLASSES ****************************************************
private data class DashboardVehicleInfo(
    val userName: String = "",
    val make: String = "",
    val model: String = "",
    val year: String = "",
    val registration: String = "",
    val mileage: String = ""
)

private data class DashboardMaintenance(
    val title: String,
    val category: String,
    val dueDate: Long?,
    val dueMileage: Int?
)

private data class DashboardActivity(
    val title: String,
    val description: String,
    val timestamp: Long
)

private data class DashboardData(
    val vehicle: DashboardVehicleInfo = DashboardVehicleInfo(),
    val weeklyFuelCents: Long = 0,
    val averageFuelCents: Double = 0.0,
    val weeklyDistanceKm: Double = 0.0,
    val averageDistanceKm: Double = 0.0,
    val maintenance: List<DashboardMaintenance> = emptyList(),
    val activities: List<DashboardActivity> = emptyList()
)
//******************************************************************************
// MAIN DASHBOARD
@Composable
fun DashboardScreen() {
    val context = LocalContext.current
    var dashboard by remember { mutableStateOf(DashboardData()) }
    var isLoading by remember { mutableStateOf(true) }
    var databaseError by remember { mutableStateOf<String?>(null) }

    // Reload every time this screen enters composition.
    LaunchedEffect(Unit) {
        isLoading = true
        databaseError = null

        try {
            dashboard = withContext(Dispatchers.IO) {
                loadDashboard(context)
            }
        } catch (e: Exception) {
            databaseError = e.message ?: "Could not read the database."
        } finally {
            isLoading = false
        }
    }

    //******************************************DISPLAY DASHBOARD CONTENT***********************************************
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // HEADER
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "AUTOCARE",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (dashboard.vehicle.userName.isBlank()) "Welcome back"
                    else "Welcome back, ${dashboard.vehicle.userName}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Your vehicle at a glance",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isLoading) {
            item {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        if (databaseError != null) {
            item {
                Text(
                    "Database error: $databaseError",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        // MY VEHICLE
        item {
            VehicleOverviewCard(dashboard.vehicle)
        }

        // WEEKLY STATISTICS
        item {
            SectionHeading("THIS WEEK")
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DashboardMetricCard(
                    label = "Fuel spending",
                    value = formatMoney(dashboard.weeklyFuelCents),
                    average = "Avg: ${formatMoney(dashboard.averageFuelCents)}",
                    modifier = Modifier.weight(1f)
                )
                DashboardMetricCard(
                    label = "Distance",
                    value = String.format(
                        Locale.US, "%.1f km", dashboard.weeklyDistanceKm
                    ),
                    average = String.format(
                        Locale.US, "Avg: %.1f km", dashboard.averageDistanceKm
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                "Averages are based on the previous four complete weeks.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // UPCOMING MAINTENANCE
        item {
            SectionHeading("UPCOMING MAINTENANCE")
        }

        if (dashboard.maintenance.isEmpty()) {
            item {
                DashboardEmptyCard(
                    "No upcoming maintenance",
                    "Plan your next service in Records to see reminders here."
                )
            }
        } else {
            items(dashboard.maintenance.size) { index ->
                MaintenanceCard(dashboard.maintenance[index])
            }
        }

        // RECENT ACTIVITY
        item {
            SectionHeading("RECENT ACTIVITY")
        }

        if (dashboard.activities.isEmpty()) {
            item {
                DashboardEmptyCard(
                    "No recent activity",
                    "Fuel purchases, maintenance and driving sessions will appear here."
                )
            }
        } else {
            items(dashboard.activities.size) { index ->
                ActivityCard(dashboard.activities[index])
            }
        }
    }
    //*********************************************************************************************************************
}

// READ ALL DASHBOARD DATA FROM SQLITE
private fun loadDashboard(context: Context): DashboardData {
    val prefs = context.getSharedPreferences(
        "autocare_setup", Context.MODE_PRIVATE
    )
    val userId = prefs.getLong("user_id", -1L) //The -1L is the fallback value if an ID hasn't been stored.
    val vehicleId = prefs.getLong("vehicle_id", -1L) //The -1L is the fallback value if an ID hasn't been stored.
    //if either ID is invalid, return an empty dashboard.
    if (userId <= 0 || vehicleId <= 0) {
        return DashboardData()
    }

    // Open the database and load all dashboard data.
    val helper = DatabaseHelper(context)
    try {
        val db = helper.readableDatabase
        val vehicle = loadVehicle(db, userId, vehicleId)

        // Start of this week: Monday at 00:00 local time.
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        // Adjust to Monday (Calendar.DAY_OF_WEEK starts on Sunday).
        val daysSinceMonday = (
            calendar.get(Calendar.DAY_OF_WEEK) + 5
        ) % 7
        // Subtract days to get to Monday.
        calendar.add(Calendar.DAY_OF_MONTH, -daysSinceMonday)
        val weekStart = calendar.timeInMillis

        // Compute previous four week boundaries using Calendar.
        val previousWeeks = mutableListOf<Long>()
        repeat(4) {
            calendar.add(Calendar.WEEK_OF_YEAR, -1)
            previousWeeks.add(calendar.timeInMillis)
        }
        
        val now = System.currentTimeMillis()

        val weeklyFuel = sumFuel(db, vehicleId, weekStart, now)
        val weeklyDistance = sumDistance(db, vehicleId, weekStart, now)
        
        var fuelAverage = 0.0
        var distanceAverage = 0.0
        var end = weekStart
        // Calculate averages over the previous four weeks.
        previousWeeks.forEach { start ->
            fuelAverage += sumFuel(db, vehicleId, start, end) / 4.0
            distanceAverage += sumDistance(db, vehicleId, start, end) / 4.0
            end = start
        }
        // Return the dashboard data.
        return DashboardData(
            vehicle = vehicle,
            weeklyFuelCents = weeklyFuel,
            averageFuelCents = fuelAverage,
            weeklyDistanceKm = weeklyDistance,
            averageDistanceKm = distanceAverage,
            maintenance = loadMaintenance(db, vehicleId),
            activities = loadActivities(db, vehicleId)
        )
    } finally {
        helper.close()
    }
}

//********************************************OPEN DB, RETRIEVE DATA, CALCULATIONS, PREPARE DATA FOR DASHBOARD*****************************************************************************
// VEHICLE DETAILS
private fun loadVehicle(
    db: SQLiteDatabase,
    userId: Long,
    vehicleId: Long
): DashboardVehicleInfo {
    val sql = """
        SELECT u.fullName, v.make, v.model, v.year,
               v.registration, v.mileage
        FROM vehicles v
        INNER JOIN user_profiles u ON v.userId = u.userId
        WHERE v.vehicleId = ? AND u.userId = ?
        LIMIT 1
    """.trimIndent()

    db.rawQuery(
        sql, arrayOf(vehicleId.toString(), userId.toString())
    ).use { cursor ->
        if (cursor.moveToFirst()) {
            return DashboardVehicleInfo(
                userName = cursor.getString(0) ?: "",
                make = cursor.getString(1) ?: "",
                model = cursor.getString(2) ?: "",
                year = if (cursor.isNull(3)) "" else cursor.getInt(3).toString(),
                registration = cursor.getString(4) ?: "",
                mileage = if (cursor.isNull(5)) "" else cursor.getInt(5).toString()
            )
        }
    }
    return DashboardVehicleInfo()
}

// FUEL SPENDING IN A DATE RANGE
private fun sumFuel(
    db: SQLiteDatabase,//open the database
    vehicleId: Long,
    from: Long,
    to: Long
): Long {
    db.rawQuery(
        """
        SELECT COALESCE(SUM(totalCostCents), 0)
        FROM fuel_records
        WHERE vehicleId = ? AND filledAt >= ? AND filledAt < ?
        """.trimIndent(),
        arrayOf(vehicleId.toString(), from.toString(), to.toString())
    ).use { cursor ->
        if (cursor.moveToFirst()) return cursor.getLong(0)
    }
    return 0L
}

// DRIVING DISTANCE IN A DATE RANGE
private fun sumDistance(
    db: SQLiteDatabase,
    vehicleId: Long,
    from: Long,
    to: Long
): Double {
    db.rawQuery(
        """
        SELECT COALESCE(SUM(distanceKm), 0)
        FROM driving_sessions
        WHERE vehicleId = ? AND startTime >= ? AND startTime < ?
        """.trimIndent(),
        arrayOf(vehicleId.toString(), from.toString(), to.toString())
    ).use { cursor ->
        if (cursor.moveToFirst()) return cursor.getDouble(0)
    }
    return 0.0
}

// UPCOMING MAINTENANCE PLANS
private fun loadMaintenance(
    db: SQLiteDatabase,
    vehicleId: Long
): List<DashboardMaintenance> {
    val plans = mutableListOf<DashboardMaintenance>()

    db.rawQuery(
        """
        SELECT title, category, dueDate, dueMileage
        FROM maintenance_plans
        WHERE vehicleId = ?
          AND UPPER(status) NOT IN ('COMPLETED', 'DONE', 'CANCELLED')
        ORDER BY
          CASE WHEN dueDate IS NULL THEN 1 ELSE 0 END,
          dueDate ASC, planId DESC
        LIMIT 3
        """.trimIndent(),
        arrayOf(vehicleId.toString())
    ).use { cursor ->
        while (cursor.moveToNext()) {
            plans.add(
                DashboardMaintenance(
                    title = cursor.getString(0) ?: "Maintenance",
                    category = cursor.getString(1) ?: "Service",
                    dueDate = if (cursor.isNull(2)) null else cursor.getLong(2),
                    dueMileage = if (cursor.isNull(3)) null else cursor.getInt(3)
                )
            )
        }
    }
    return plans
}

// RECENT FUEL, MAINTENANCE AND DRIVING ACTIVITY
private fun loadActivities(
    db: SQLiteDatabase,
    vehicleId: Long
): List<DashboardActivity> {
    val activities = mutableListOf<DashboardActivity>()
    val args = arrayOf(vehicleId.toString())

    db.rawQuery(
        """
        SELECT filledAt, litres, totalCostCents
        FROM fuel_records
        WHERE vehicleId = ?
        ORDER BY filledAt DESC
        LIMIT 5
        """.trimIndent(),
        args
    ).use { cursor ->
        while (cursor.moveToNext()) {
            val litres = cursor.getDouble(1)
            val cents = cursor.getLong(2)

            activities.add(
                DashboardActivity(
                    title = "Fuel purchase",
                    description = String.format(
                        Locale.US, "%.1f L • %s",
                        litres, formatMoney(cents)
                    ),
                    timestamp = cursor.getLong(0)
                )
            )
        }
    }

    db.rawQuery(
        """
        SELECT title, serviceDate, costCents
        FROM maintenance_records
        WHERE vehicleId = ?
        ORDER BY serviceDate DESC
        LIMIT 5
        """.trimIndent(),
        args
    ).use { cursor ->
        while (cursor.moveToNext()) {
            activities.add(
                DashboardActivity(
                    title = cursor.getString(0) ?: "Maintenance service",
                    description = "Maintenance • ${formatMoney(cursor.getLong(2))}",
                    timestamp = cursor.getLong(1)
                )
            )
        }
    }

    db.rawQuery(
        """
        SELECT startTime, distanceKm, durationSeconds
        FROM driving_sessions
        WHERE vehicleId = ?
        ORDER BY startTime DESC
        LIMIT 5
        """.trimIndent(),
        args
    ).use { cursor ->
        while (cursor.moveToNext()) {
            val km = cursor.getDouble(1)
            val minutes = cursor.getLong(2) / 60

            activities.add(
                DashboardActivity(
                    title = "Driving session",
                    description = String.format(
                        Locale.US, "%.2f km • %d min", km, minutes
                    ),
                    timestamp = cursor.getLong(0)
                )
            )
        }
    }

    return activities.sortedByDescending { it.timestamp }.take(5)
}
//**************************************************************************************************************************************************************    

// FORMATTING 
private fun formatMoney(cents: Long): String {
    return String.format(Locale.US, "€%.2f", cents / 100.0)
}

private fun formatMoney(cents: Double): String {
    return String.format(Locale.US, "€%.2f", cents / 100.0)
}

private fun formatDate(timestamp: Long): String {
    return SimpleDateFormat(
        "dd MMM yyyy", Locale.getDefault()
    ).format(Date(timestamp))
}

// VEHICLE CARD
@Composable
private fun VehicleOverviewCard(vehicle: DashboardVehicleInfo) {
    val hasVehicle = vehicle.make.isNotBlank() || vehicle.model.isNotBlank()

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "MY VEHICLE",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                if (hasVehicle) "${vehicle.make} ${vehicle.model}".trim()
                else "No vehicle registered",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            if (hasVehicle) {
                Text(
                    listOf(vehicle.year, vehicle.registration)
                        .filter { it.isNotBlank() }
                        .joinToString("  •  "),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Current mileage",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        if (vehicle.mileage.isBlank()) "Unknown"
                        else "${vehicle.mileage} km",
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(
                    "No vehicle found in SQLite.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// SECTION TITLE
@Composable
private fun SectionHeading(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
    )
}

// WEEKLY METRIC CARD
@Composable
private fun DashboardMetricCard(
    label: String,
    value: String,
    average: String,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                average,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// MAINTENANCE CARD
@Composable
private fun MaintenanceCard(plan: DashboardMaintenance) {
    val dueText = when {
        plan.dueDate != null -> {
            val label = if (plan.dueDate < System.currentTimeMillis()) {
                "Overdue"
            } else {
                "Due"
            }
            "$label: ${formatDate(plan.dueDate)}"
        }
        plan.dueMileage != null -> "Due at ${plan.dueMileage} km"
        else -> "No due date set"
    }

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(plan.title, fontWeight = FontWeight.Bold)
            Text(
                plan.category,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(dueText, color = MaterialTheme.colorScheme.primary)

            if (plan.dueDate != null && plan.dueMileage != null) {
                Text(
                    "Mileage reminder: ${plan.dueMileage} km",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

// RECENT ACTIVITY CARD
@Composable
private fun ActivityCard(activity: DashboardActivity) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(activity.title, fontWeight = FontWeight.Bold)
            Text(
                activity.description,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                formatDate(activity.timestamp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// EMPTY CARD
@Composable
private fun DashboardEmptyCard(
    title: String,
    description: String
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                description,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
