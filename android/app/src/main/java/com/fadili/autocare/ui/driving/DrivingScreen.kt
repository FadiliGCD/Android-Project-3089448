package com.fadili.autocare.ui.driving

import android.content.ContentValues
import android.content.Context

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material3.*

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import com.fadili.autocare.database.DatabaseHelper

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext


// MAIN DRIVING SCREEN ************************************

@Composable
fun DrivingScreen() {

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Journey status: READY, RUNNING or PAUSED
    var tripStatus by rememberSaveable {
        mutableStateOf("READY")
    }

    // Active driving duration, excluding paused time
    var elapsedSeconds by rememberSaveable {
        mutableIntStateOf(0)
    }

    // Actual time the journey was started
    var startTime by rememberSaveable {
        mutableLongStateOf(0L)
    }

    var showEndDialog by remember {
        mutableStateOf(false)
    }

    var isSaving by remember {
        mutableStateOf(false)
    }

    var saveError by remember {
        mutableStateOf<String?>(null)
    }

    var saveMessage by remember {
        mutableStateOf<String?>(null)
    }


    // JOURNEY TIMER *************************************

    LaunchedEffect(tripStatus) {

        while (tripStatus == "RUNNING") {

            delay(1000)

            elapsedSeconds += 1
        }
    }

    val formattedDuration = formatDuration(elapsedSeconds)


    // MAIN UI *******************************************

    LazyColumn(
        modifier = Modifier.fillMaxSize(),

        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 20.dp,
            bottom = 24.dp
        ),

        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {

        // HEADER ****************************************

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Text(
                    text = "Driving Mode",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Monitor your journey in real time.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = when (tripStatus) {
                        "RUNNING" -> "Status: Driving"
                        "PAUSED" -> "Status: Paused"
                        else -> "Status: Ready"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }


        // MAP PLACEHOLDER *******************************

        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),

                    contentAlignment = Alignment.Center
                ) {

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {

                        Text(
                            text = "MAP",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(
                            text = "Live map will appear here",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text(
                            text = "GPS and Google Maps are not connected yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }


        // SPEEDOMETER ***********************************

        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),

                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Text(
                        text = "CURRENT SPEED",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {

                        Text(
                            text = "0",
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(
                            text = "km/h",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }

                    Text(
                        text = "GPS not connected",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }


        // JOURNEY STATISTICS ****************************

        item {
            Text(
                text = "JOURNEY STATISTICS",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    DrivingStatCard(
                        title = "DISTANCE",
                        value = "0.00",
                        unit = "km",
                        modifier = Modifier.weight(1f)
                    )

                    DrivingStatCard(
                        title = "DURATION",
                        value = formattedDuration,
                        unit = "active time",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    DrivingStatCard(
                        title = "MAX SPEED",
                        value = "0",
                        unit = "km/h",
                        modifier = Modifier.weight(1f)
                    )

                    DrivingStatCard(
                        title = "MOTION EVENTS",
                        value = "0",
                        unit = "events",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }


        // JOURNEY CONTROLS ******************************

        item {
            Text(
                text = "JOURNEY CONTROLS",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        item {

            when (tripStatus) {

                "READY" -> {

                    Button(
                        onClick = {

                            elapsedSeconds = 0

                            startTime =
                                System.currentTimeMillis()

                            saveError = null
                            saveMessage = null

                            tripStatus = "RUNNING"
                        },

                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),

                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Start Driving")
                    }
                }


                "RUNNING" -> {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        OutlinedButton(
                            onClick = {
                                tripStatus = "PAUSED"
                            },

                            enabled = !isSaving,

                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                        ) {
                            Text("Pause")
                        }

                        Button(
                            onClick = {
                                tripStatus = "PAUSED"
                                showEndDialog = true
                            },

                            enabled = !isSaving,

                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                        ) {
                            Text("End Journey")
                        }
                    }
                }


                "PAUSED" -> {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        OutlinedButton(
                            onClick = {
                                tripStatus = "RUNNING"
                                saveError = null
                            },

                            enabled = !isSaving,

                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                        ) {
                            Text("Resume")
                        }

                        Button(
                            onClick = {
                                showEndDialog = true
                            },

                            enabled = !isSaving,

                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                        ) {
                            Text("End Journey")
                        }
                    }
                }
            }
        }


        // STATUS MESSAGES *******************************

        if (saveError != null) {

            item {
                Text(
                    text = "Error: $saveError",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (saveMessage != null) {

            item {
                Text(
                    text = saveMessage.orEmpty(),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        item {
            Text(
                text = "GPS and accelerometer integration is pending. " +
                    "Completed journeys currently save duration only. " +
                    "Tracking stops if the screen is closed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }


    // END JOURNEY DIALOG ********************************

    if (showEndDialog) {

        AlertDialog(
            onDismissRequest = {
                if (!isSaving) {
                    showEndDialog = false
                }
            },

            title = {
                Text("End Journey?")
            },

            text = {

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Text(
                        text = "Duration: $formattedDuration"
                    )

                    Text(
                        text = "The journey will be saved to the SQLite database."
                    )

                    Text(
                        text = "Distance and speed are not recorded yet."
                    )

                    if (isSaving) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },

            confirmButton = {

                TextButton(
                    enabled = !isSaving,

                    onClick = {

                        isSaving = true
                        saveError = null

                        scope.launch {

                            try {

                                // Run SQLite operations off
                                // the main UI thread.
                                withContext(Dispatchers.IO) {

                                    saveDrivingSession(
                                        context = context,
                                        startTime = startTime,
                                        endTime =
                                            System.currentTimeMillis(),
                                        durationSeconds =
                                            elapsedSeconds.toLong()
                                    )
                                }

                                // Save succeeded
                                showEndDialog = false

                                elapsedSeconds = 0
                                startTime = 0L
                                tripStatus = "READY"

                                saveMessage =
                                    "Journey saved successfully."

                            } catch (exception: Exception) {

                                saveError =
                                    exception.message
                                        ?: "Could not save journey."

                                showEndDialog = false

                                // Keep paused journey available
                                // in case the user wants to retry.
                                tripStatus = "PAUSED"

                            } finally {

                                isSaving = false
                            }
                        }
                    }
                ) {
                    Text("Save Journey")
                }
            },

            dismissButton = {

                TextButton(
                    enabled = !isSaving,

                    onClick = {
                        showEndDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}


// SAVE A COMPLETED JOURNEY TO SQLITE *********************

private fun saveDrivingSession(
    context: Context,
    startTime: Long,
    endTime: Long,
    durationSeconds: Long
) {

    // The vehicle ID was stored during onboarding.
    val prefs = context.getSharedPreferences(
        "autocare_setup",
        Context.MODE_PRIVATE
    )

    val vehicleId = prefs.getLong(
        "vehicle_id",
        -1L
    )

    if (vehicleId == -1L) {

        throw IllegalStateException(
            "No registered vehicle found. Complete onboarding first."
        )
    }

    val helper = DatabaseHelper(context)

    try {

        val db = helper.writableDatabase

        val values = ContentValues().apply {

            put("vehicleId", vehicleId)

            put("startTime", startTime)
            put("endTime", endTime)

            // Actual GPS distance is not available yet.
            put("distanceKm", 0.0)

            // Duration measured by the frontend timer.
            put("durationSeconds", durationSeconds)

            // Maximum speed is unknown until GPS is added.
            putNull("maxSpeedKmh")
        }

        db.insertOrThrow(
            "driving_sessions",
            null,
            values
        )

    } finally {

        helper.close()
    }
}


// STATISTICS CARD ****************************************

@Composable
private fun DrivingStatCard(
    title: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {

    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp)
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),

            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = unit,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}


// FORMAT JOURNEY DURATION ********************************

private fun formatDuration(
    totalSeconds: Int
): String {

    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return if (hours > 0) {

        "%02d:%02d:%02d".format(
            hours,
            minutes,
            seconds
        )

    } else {

        "%02d:%02d".format(
            minutes,
            seconds
        )
    }
}

