package com.fadili.autocare.ui.dashboard

import android.content.Context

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


// DASHBOARD DATA ******************************************

private data class DashboardVehicleInfo(
    val userName: String = "",
    val make: String = "",
    val model: String = "",
    val year: String = "",
    val registration: String = "",
    val mileage: String = ""
)


// MAIN DASHBOARD SCREEN ***********************************

@Composable
fun DashboardScreen() {

    val context = LocalContext.current

    // Stores vehicle data retrieved from SQLite
    var vehicleInfo by remember {
        mutableStateOf(DashboardVehicleInfo())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var databaseError by remember {
        mutableStateOf<String?>(null)
    }

    // Read the database when the Dashboard is first displayed.
    LaunchedEffect(Unit) {

        isLoading = true
        databaseError = null

        try {

            vehicleInfo = withContext(Dispatchers.IO) {
                loadVehicleFromDatabase(context)
            }

        } catch (exception: Exception) {

            databaseError =
                exception.message ?: "Could not read database."

        } finally {

            isLoading = false
        }
    }


    // DASHBOARD LAYOUT **********************************

    LazyColumn(
        modifier = Modifier.fillMaxSize(),

        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 20.dp,
            bottom = 24.dp
        ),

        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {

        // HEADER ****************************************

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {

                Text(
                    text = "AUTOCARE",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = if (vehicleInfo.userName.isBlank())
                        "Welcome back"
                    else
                        "Welcome back, ${vehicleInfo.userName}",

                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Your vehicle at a glance",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }


        // DATABASE STATUS *******************************

        if (isLoading) {

            item {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (databaseError != null) {

            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),

                    colors = CardDefaults.elevatedCardColors(
                        containerColor =
                            MaterialTheme.colorScheme.errorContainer
                    )
                ) {

                    Text(
                        text = "Database error: $databaseError",
                        modifier = Modifier.padding(16.dp),
                        color =
                            MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }


        // MY VEHICLE ************************************

        item {
            VehicleOverviewCard(
                vehicle = vehicleInfo
            )
        }


        // WEEKLY INFORMATION ****************************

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
                    value = "€—",
                    average = "Avg: —",
                    modifier = Modifier.weight(1f)
                )

                DashboardMetricCard(
                    label = "Distance",
                    value = "— km",
                    average = "Avg: —",
                    modifier = Modifier.weight(1f)
                )
            }
        }


        // UPCOMING MAINTENANCE **************************

        item {
            SectionHeading("UPCOMING MAINTENANCE")
        }

        item {
            DashboardEmptyCard(
                title = "No upcoming maintenance",
                description =
                    "Plan your next service in Records to see reminders here."
            )
        }


        // RECENT ACTIVITY *******************************

        item {
            SectionHeading("RECENT ACTIVITY")
        }

        item {
            DashboardEmptyCard(
                title = "No recent activity",
                description =
                    "Your latest fuel purchases, maintenance records " +
                    "and driving sessions will appear here."
            )
        }
    }
}


// READ USER AND VEHICLE FROM SQLITE **********************

private fun loadVehicleFromDatabase(
    context: Context
): DashboardVehicleInfo {

    // SharedPreferences stores only the IDs.
    val prefs = context.getSharedPreferences(
        "autocare_setup",
        Context.MODE_PRIVATE
    )

    val userId = prefs.getLong("user_id", -1L)
    val vehicleId = prefs.getLong("vehicle_id", -1L)

    // No registration found.
    if (userId == -1L || vehicleId == -1L) {
        return DashboardVehicleInfo()
    }

    val helper = DatabaseHelper(context)

    try {

        val db = helper.readableDatabase

        // Join the user and vehicle tables.
        // This lets us retrieve both using one query.

        val sql = """
            SELECT
                u.fullName,
                v.make,
                v.model,
                v.year,
                v.registration,
                v.mileage

            FROM vehicles v

            INNER JOIN user_profiles u
                ON v.userId = u.userId

            WHERE v.vehicleId = ?
                AND u.userId = ?

            LIMIT 1
        """.trimIndent()

        db.rawQuery(
            sql,
            arrayOf(
                vehicleId.toString(),
                userId.toString()
            )
        ).use { cursor ->

            if (cursor.moveToFirst()) {

                return DashboardVehicleInfo(

                    userName = cursor.getString(0),

                    make = cursor.getString(1),

                    model = cursor.getString(2),

                    year = cursor.getInt(3).toString(),

                    registration = cursor.getString(4),

                    mileage = cursor.getInt(5).toString()
                )
            }
        }

    } finally {

        helper.close()
    }

    return DashboardVehicleInfo()
}


// VEHICLE OVERVIEW CARD **********************************

@Composable
private fun VehicleOverviewCard(
    vehicle: DashboardVehicleInfo
) {

    val hasVehicle =
        vehicle.make.isNotBlank() ||
        vehicle.model.isNotBlank()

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
                text = "MY VEHICLE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = if (hasVehicle)
                    "${vehicle.make} ${vehicle.model}".trim()
                else
                    "No vehicle registered",

                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            if (hasVehicle) {

                Text(
                    text = listOf(
                        vehicle.year,
                        vehicle.registration
                    )
                        .filter { it.isNotBlank() }
                        .joinToString("  •  "),

                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {

                    Text(
                        text = "Current mileage",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "${vehicle.mileage} km",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

            } else {

                Text(
                    text = "No vehicle found in SQLite.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}


// DASHBOARD SECTION HEADINGS ****************************

@Composable
private fun SectionHeading(
    title: String
) {

    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold
    )
}


// WEEKLY STATISTICS CARD *********************************

@Composable
private fun DashboardMetricCard(
    label: String,
    value: String,
    average: String,
    modifier: Modifier = Modifier
) {

    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),

        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = average,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}


// EMPTY STATE CARD ***************************************

@Composable
private fun DashboardEmptyCard(
    title: String,
    description: String
) {

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),

        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {

        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
