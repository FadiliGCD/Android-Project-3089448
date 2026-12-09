package com.fadili.autocare.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// MAIN DASHBOARD SCREEN
@Composable
fun DashboardScreen() {

    val context = LocalContext.current

    // Read the vehicle information saved during onboarding.
    // These values currently come from SharedPreferences.
    val vehicleInfo = remember(context) {
        val prefs = context.getSharedPreferences(
            "autocare_setup",
            android.content.Context.MODE_PRIVATE
        )

        val saved = prefs.all

        DashboardVehicleInfo(
            userName = saved["user_name"]?.toString().orEmpty(),
            make = saved["vehicle_make"]?.toString().orEmpty(),
            model = saved["vehicle_model"]?.toString().orEmpty(),
            year = saved["vehicle_year"]?.toString().orEmpty(),
            registration = saved["vehicle_registration"]?.toString().orEmpty(),
            mileage = saved["vehicle_mileage"]?.toString().orEmpty()
        )
    }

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

        // MY VEHICLE ************************************
        item {
            VehicleOverviewCard(vehicleInfo)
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
                    value = "€—", //place holder
                    average = "Avg: —", //place holder
                    modifier = Modifier.weight(1f)
                )

                DashboardMetricCard(
                    label = "Distance",
                    value = "— km",  //place holder
                    average = "Avg: —",  //place holder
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
                description = "Plan your next service in Records to see reminders here."
            )
        }

        // RECENT ACTIVITY *******************************
        item {
            SectionHeading("RECENT ACTIVITY")
        }

        item {
            DashboardEmptyCard(
                title = "No recent activity",
                description = "Your latest fuel purchases, maintenance records and driving sessions will appear here."
            )
        }
    }
}

// VEHICLE MODEL FOR THE DASHBOARD
private data class DashboardVehicleInfo(
    val userName: String,
    val make: String,
    val model: String,
    val year: String,
    val registration: String,
    val mileage: String
)

// VEHICLE OVERVIEW CARD
@Composable
private fun VehicleOverviewCard(
    vehicle: DashboardVehicleInfo
) {

    val hasVehicle = vehicle.make.isNotBlank() ||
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
                    ).filter { it.isNotBlank() }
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
                        text = if (vehicle.mileage.isBlank())
                            "— km"
                        else
                            "${vehicle.mileage} km",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

            } else {

                Text(
                    text = "Add your vehicle information in Settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// DASHBOARD SECTION HEADINGS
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

// WEEKLY STATISTICS CARD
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

// EMPTY STATE CARD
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
