
package com.fadili.autocare.ui.driving

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material3.*

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import kotlinx.coroutines.delay

// MAIN DRIVING SCREEN ************************************

@Composable
fun DrivingScreen() {

    // UI state only. No GPS tracking yet.
    var tripStatus by rememberSaveable {
        mutableStateOf("READY")
    }

    var elapsedSeconds by rememberSaveable {
        mutableIntStateOf(0)
    }

    var showEndDialog by remember {
        mutableStateOf(false)
    }

    // Temporary UI timer.
    // Later the ViewModel will calculate real trip duration.
    LaunchedEffect(tripStatus) {
        while (tripStatus == "RUNNING") {
            delay(1000)
            elapsedSeconds += 1
        }
    }

    val formattedDuration = formatDuration(elapsedSeconds)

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

                AssistChip(
                    onClick = {},
                    enabled = false,
                    label = {
                        Text(
                            when (tripStatus) {
                                "RUNNING" -> "Timer running"
                                "PAUSED" -> "Paused"
                                else -> "Ready"
                            }
                        )
                    }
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
                        text = "Awaiting GPS integration",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // STATISTICS ************************************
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
                        unit = "timer",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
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

        // DRIVING CONTROLS *******************************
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
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        OutlinedButton(
                            onClick = {
                                tripStatus = "PAUSED"
                            },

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
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        OutlinedButton(
                            onClick = {
                                tripStatus = "RUNNING"
                            },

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

        // INFORMATION ***********************************
        item {
            Text(
                text = "Frontend preview only. The timer works, but GPS, speed, distance, accelerometer events and trip saving are not active.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    // END JOURNEY CONFIRMATION **************************
    if (showEndDialog) {

        AlertDialog(
            onDismissRequest = {
                showEndDialog = false
            },

            title = {
                Text("End Journey?")
            },

            text = {
                Text(
                    "Elapsed time: $formattedDuration\n\n" +
                    "This is a UI demonstration. " +
                    "The journey will not be saved to the database."
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {
                        showEndDialog = false
                        elapsedSeconds = 0
                        tripStatus = "READY"
                    }
                ) {
                    Text("End")
                }
            },

            dismissButton = {

                TextButton(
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

// TIME FORMATTER ******************************************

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
