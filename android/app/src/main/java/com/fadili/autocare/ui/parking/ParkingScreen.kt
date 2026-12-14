package com.fadili.autocare.ui.parking

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fadili.autocare.database.DatabaseHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Parking information retrieved from SQLite
private data class SavedParking(
    val parkingId: Long,
    val latitude: Double,
    val longitude: Double,
    val savedAt: Long
)

@Composable
fun ParkingScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var parking by remember { mutableStateOf<SavedParking?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // Read the latest saved parking location when the screen opens.
    LaunchedEffect(Unit) {
        try {
            parking = withContext(Dispatchers.IO) {
                loadParking(context)
            }
        } catch (e: Exception) {
            error = e.message ?: "Could not load parking location."
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Find My Car", style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold)
                Text("Never forget where you parked.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // MAP PLACEHOLDER
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(230.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("MAP", style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold)
                        Text("Parking Map", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "The interactive map will be added with GPS integration.",
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }
        }

        // PARKING DETAILS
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
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("PARKING LOCATION", fontWeight = FontWeight.Bold)
                        Text(
                            if (parking != null) "SAVED" else "NOT SAVED",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        if (parking != null) "Vehicle location saved"
                        else "No parking location saved",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (parking != null) {
                        val saved = parking!!
                        Text("Latitude: ${saved.latitude}")
                        Text("Longitude: ${saved.longitude}")
                        HorizontalDivider()
                        ParkingInfoField(
                            "Saved at",
                            SimpleDateFormat(
                                "dd MMM yyyy, HH:mm", Locale.getDefault()
                            ).format(Date(saved.savedAt))
                        )
                        ParkingInfoField("GPS accuracy", "Not available (manual entry)")
                    } else {
                        Text(
                            "Save your vehicle's location when you park.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // DIRECTION AND DISTANCE
        item {
            Text("FIND YOUR VEHICLE",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold)
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ParkingMetricCard("DIRECTION", "—", "Compass", Modifier.weight(1f))
                ParkingMetricCard("DISTANCE", "— m", "To your car", Modifier.weight(1f))
            }
        }

        // CONTROLS
        item {
            Text("PARKING CONTROLS",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { showSaveDialog = true },
                    enabled = !isSaving,
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text("Save Parking Location")
                }

                OutlinedButton(
                    onClick = {
                        parking?.let { saved ->
                            val uri = Uri.parse(
                                "geo:0,0?q=${saved.latitude},${saved.longitude}(My+Car)"
                            )
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, uri)
                                )
                            } catch (e: Exception) {
                                error = "No compatible maps app found."
                            }
                        }
                    },
                    enabled = parking != null,
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text("Navigate to My Car")
                }

                if (parking != null) {
                    TextButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear Parking Location")
                    }
                }
            }
        }

        if (error != null) {
            item {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
            }
        }

        item {
            Text(
                "Parking coordinates are entered manually for now. " +
                    "GPS, compass and live distance tracking will be added next.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    // SAVE DIALOG
    if (showSaveDialog) {
        var latitude by remember { mutableStateOf("") }
        var longitude by remember { mutableStateOf("") }

        val lat = latitude.toDoubleOrNull()
        val lon = longitude.toDoubleOrNull()
        val valid = lat != null && lat in -90.0..90.0 &&
            lon != null && lon in -180.0..180.0

        AlertDialog(
            onDismissRequest = { if (!isSaving) showSaveDialog = false },
            title = { Text("Save Parking Location") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Enter coordinates for testing. GPS will replace this later.")
                    OutlinedTextField(
                        value = latitude,
                        onValueChange = { latitude = it },
                        label = { Text("Latitude") },
                        placeholder = { Text("e.g. 53.3498") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal
                        ),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = longitude,
                        onValueChange = { longitude = it },
                        label = { Text("Longitude") },
                        placeholder = { Text("e.g. -6.2603") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal
                        ),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = valid && !isSaving,
                    onClick = {
                        if (lat != null && lon != null) {
                            isSaving = true
                            error = null
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) {
                                        saveParking(context, lat, lon)
                                    }
                                    parking = withContext(Dispatchers.IO) {
                                        loadParking(context)
                                    }
                                    showSaveDialog = false
                                } catch (e: Exception) {
                                    error = e.message ?: "Failed to save location."
                                } finally {
                                    isSaving = false
                                }
                            }
                        }
                    }
                ) {
                    Text(if (isSaving) "Saving..." else "Save")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = { showSaveDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // CLEAR CONFIRMATION
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSaving) showClearDialog = false },
            title = { Text("Clear Parking Location?") },
            text = { Text("This will delete the saved parking location from SQLite.") },
            confirmButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        isSaving = true
                        scope.launch {
                            try {
                                val parkingId = parking?.parkingId
                                if (parkingId != null) {
                                    withContext(Dispatchers.IO) {
                                        deleteParking(context, parkingId)
                                    }
                                }
                                parking = withContext(Dispatchers.IO) {
                                    loadParking(context)
                                }
                                showClearDialog = false
                                error = null
                            } catch (e: Exception) {
                                error = e.message ?: "Could not delete location."
                            } finally {
                                isSaving = false
                            }
                        }
                    }
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = { showClearDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

// SQLITE OPERATIONS
private fun getVehicleId(context: Context): Long {
    val prefs = context.getSharedPreferences("autocare_setup", Context.MODE_PRIVATE)
    return prefs.getLong("vehicle_id", -1L).also {
        require(it > 0) { "No registered vehicle found." }
    }
}

private fun saveParking(context: Context, latitude: Double, longitude: Double) {
    val vehicleId = getVehicleId(context)
    val helper = DatabaseHelper(context)
    try {
        val values = ContentValues().apply {
            put("vehicleId", vehicleId)
            put("latitude", latitude)
            put("longitude", longitude)
            putNull("accuracyMetres")
            put("savedAt", System.currentTimeMillis())
        }
        helper.writableDatabase.insertOrThrow("parking_locations", null, values)
    } finally {
        helper.close()
    }
}

private fun loadParking(context: Context): SavedParking? {
    val vehicleId = getVehicleId(context)
    val helper = DatabaseHelper(context)
    try {
        helper.readableDatabase.query(
            "parking_locations",
            arrayOf("parkingId", "latitude", "longitude", "savedAt"),
            "vehicleId = ?",
            arrayOf(vehicleId.toString()),
            null, null, "savedAt DESC, parkingId DESC", "1"
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return SavedParking(
                    cursor.getLong(0),
                    cursor.getDouble(1),
                    cursor.getDouble(2),
                    cursor.getLong(3)
                )
            }
        }
        return null
    } finally {
        helper.close()
    }
}

private fun deleteParking(context: Context, parkingId: Long) {
    val vehicleId = getVehicleId(context)
    val helper = DatabaseHelper(context)
    try {
        helper.writableDatabase.delete(
            "parking_locations",
            "parkingId = ? AND vehicleId = ?",
            arrayOf(parkingId.toString(), vehicleId.toString())
        )
    } finally {
        helper.close()
    }
}

// SMALL REUSABLE UI COMPONENTS
@Composable
private fun ParkingInfoField(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ParkingMetricCard(
    title: String,
    value: String,
    description: String,
    modifier: Modifier = Modifier
) {
    ElevatedCard(modifier = modifier, shape = RoundedCornerShape(18.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
