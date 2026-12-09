package com.fadili.autocare.ui.parking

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

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// FIND MY CAR SCREEN **************************************

@Composable
fun ParkingScreen() {

    // Temporary frontend state.
    // No GPS coordinates are saved yet.
    var previewSaved by rememberSaveable {
        mutableStateOf(false)
    }

    var parkingNote by rememberSaveable {
        mutableStateOf("")
    }

    var savedTime by rememberSaveable {
        mutableStateOf("")
    }

    var showSaveDialog by remember {
        mutableStateOf(false)
    }

    var showClearDialog by remember {
        mutableStateOf(false)
    }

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
                    text = "Find My Car",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Never forget where you parked.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        .height(230.dp),
                    contentAlignment = Alignment.Center
                ) {

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        Text(
                            text = "MAP",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(
                            text = "Parking Map",
                            style = MaterialTheme.typography.titleLarge
                        )

                        Text(
                            text = "Your location and parked vehicle will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(
                                horizontal = 20.dp
                            )
                        )
                    }
                }
            }
        }

        // PARKING LOCATION DETAILS **********************
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Text(
                            text = "PARKING LOCATION",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = if (previewSaved)
                                "PREVIEW"
                            else
                                "NOT SAVED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = if (previewSaved)
                            "Parking card preview"
                        else
                            "No parking location saved",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = if (previewSaved)
                            "This is a UI preview. No GPS location has been recorded."
                        else
                            "Save your vehicle's location when you park.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {

                        ParkingInfoField(
                            label = "Saved at",
                            value = if (previewSaved)
                                savedTime
                            else
                                "—",
                            modifier = Modifier.weight(1f)
                        )

                        ParkingInfoField(
                            label = "GPS accuracy",
                            value = "—",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (previewSaved && parkingNote.isNotBlank()) {

                        HorizontalDivider()

                        ParkingInfoField(
                            label = "Parking notes",
                            value = parkingNote
                        )
                    }
                }
            }
        }

        // NAVIGATION INFORMATION ************************
        item {
            Text(
                text = "FIND YOUR VEHICLE",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                ParkingMetricCard(
                    title = "DIRECTION",
                    value = "—",
                    description = "Compass",
                    modifier = Modifier.weight(1f)
                )

                ParkingMetricCard(
                    title = "DISTANCE",
                    value = "— m",
                    description = "To your car",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // ACTIONS ****************************************
        item {
            Text(
                text = "PARKING CONTROLS",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Button(
                    onClick = {
                        showSaveDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Save Parking Location")
                }

                OutlinedButton(
                    onClick = {
                        // Enabled after GPS integration.
                    },
                    enabled = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text("Navigate to My Car")
                }

                if (previewSaved) {

                    TextButton(
                        onClick = {
                            showClearDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear Preview")
                    }
                }
            }
        }

        // STATUS MESSAGE ********************************
        item {
            Text(
                text = "Frontend preview only. GPS, compass, Google Maps and permanent parking storage are not connected yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    // SAVE PREVIEW DIALOG *******************************
    if (showSaveDialog) {

        SaveParkingDialog(
            initialNote = parkingNote,

            onDismiss = {
                showSaveDialog = false
            },

            onPreview = { note ->

                parkingNote = note

                savedTime = SimpleDateFormat(
                    "dd MMM yyyy, HH:mm",
                    Locale.getDefault()
                ).format(Date())

                previewSaved = true
                showSaveDialog = false
            }
        )
    }

    // CLEAR PREVIEW CONFIRMATION ************************
    if (showClearDialog) {

        AlertDialog(
            onDismissRequest = {
                showClearDialog = false
            },

            title = {
                Text("Clear Parking Preview?")
            },

            text = {
                Text(
                    "This will reset the temporary parking card preview."
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {
                        previewSaved = false
                        parkingNote = ""
                        savedTime = ""
                        showClearDialog = false
                    }
                ) {
                    Text("Clear")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        showClearDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

// PARKING INFORMATION FIELD ******************************

@Composable
private fun ParkingInfoField(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

// COMPASS / DISTANCE CARD ********************************

@Composable
private fun ParkingMetricCard(
    title: String,
    value: String,
    description: String,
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

            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// SAVE PARKING FORM **************************************

@Composable
private fun SaveParkingDialog(
    initialNote: String,
    onDismiss: () -> Unit,
    onPreview: (String) -> Unit
) {

    var note by remember(initialNote) {
        mutableStateOf(initialNote)
    }

    AlertDialog(
        onDismissRequest = onDismiss,

        title = {
            Text("Save Parking Location")
        },

        text = {

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                Text(
                    text = "GPS is not connected yet. You can preview how the saved parking information will look, but this will not save a real location."
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        note = it
                    },
                    label = {
                        Text("Parking notes (optional)")
                    },
                    placeholder = {
                        Text("e.g. Level 2, Section B")
                    },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },

        confirmButton = {

            TextButton(
                onClick = {
                    onPreview(note.trim())
                }
            ) {
                Text("Show Preview")
            }
        },

        dismissButton = {

            TextButton(
                onClick = onDismiss
            ) {
                Text("Cancel")
            }
        }
    )
}
