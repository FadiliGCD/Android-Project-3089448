package com.fadili.autocare.ui.parking

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.location.Location
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fadili.autocare.database.DatabaseHelper
import com.fadili.autocare.sensors.location.GpsTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class SavedParking(
    val parkingId: Long,
    val latitude: Double,
    val longitude: Double,
    val accuracyMetres: Float?,
    val savedAt: Long
)

@Composable
fun ParkingScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gpsTracker = remember(context) { GpsTracker(context) }

    var parking by remember { mutableStateOf<SavedParking?>(null) }
    var isLocating by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // Read saved parking coordinates from SQLite.
    LaunchedEffect(Unit) {
        try {
            parking = withContext(Dispatchers.IO) { loadParking(context) }
        } catch (e: Exception) {
            error = e.message ?: "Could not load parking location."
        }
    }

    // Stop GPS updates when leaving this screen.
    DisposableEffect(gpsTracker) {
        onDispose { gpsTracker.stopTracking() }
    }

    // Avoid waiting indefinitely for a GPS fix.
    LaunchedEffect(isLocating) {
        if (isLocating) {
            delay(25000)
            if (isLocating) {
                gpsTracker.stopTracking()
                isLocating = false
                error = "GPS timed out. Try again with location services enabled."
            }
        }
    }

    // Called after receiving location permission.
    fun startGps() {
        error = null

        if (!gpsTracker.hasPermission()) {
            error = "Precise location permission is required."
            return
        }

        isLocating = true
        gpsTracker.startTracking(
            onLocation = { location ->
                if (isLocating) {
                    gpsTracker.stopTracking()
                    isLocating = false
                    isSaving = true

                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                saveParking(context, location)
                            }
                            parking = withContext(Dispatchers.IO) {
                                loadParking(context)
                            }
                            error = null
                        } catch (e: Exception) {
                            error = e.message ?: "Could not save parking location."
                        } finally {
                            isSaving = false
                        }
                    }
                }
            },
            onError = { message ->
                isLocating = false
                error = message
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val preciseGranted =
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true

        if (preciseGranted) {
            startGps()
        } else {
            error = "Precise location permission is needed to save your car's position."
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Find My Car",
                    style = MaterialTheme.typography.headlineMedium,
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
                        Text("MAP",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold)
                        Text("Parking Map",
                            style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Your saved parking position can be opened in Maps.",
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

                    val saved = parking
                    if (saved != null) {
                        Text("Latitude: ${saved.latitude}")
                        Text("Longitude: ${saved.longitude}")
                        HorizontalDivider()

                        ParkingInfoField(
                            "Saved at",
                            SimpleDateFormat(
                                "dd MMM yyyy, HH:mm", Locale.getDefault()
                            ).format(Date(saved.savedAt))
                        )
                        ParkingInfoField(
                            "GPS accuracy",
                            saved.accuracyMetres?.let {
                                "${it.toInt()} metres"
                            } ?: "Unknown"
                        )
                    } else {
                        Text(
                            "Save your vehicle's GPS position when you park.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // FIND YOUR VEHICLE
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

        // PARKING CONTROLS
        item {
            Text("PARKING CONTROLS",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        if (gpsTracker.hasPermission()) {
                            startGps()
                        } else {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        }
                    },
                    enabled = !isLocating && !isSaving,
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text(
                        when {
                            isLocating -> "Finding GPS location..."
                            isSaving -> "Saving..."
                            else -> "Save Parking Location"
                        }
                    )
                }

                OutlinedButton(
                    onClick = {
                        parking?.let { saved ->
                            val uri = Uri.parse(
                                "geo:0,0?q=${saved.latitude},${saved.longitude}(My%20Car)"
                            )
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            } catch (e: Exception) {
                                error = "No compatible maps app found."
                            }
                        }
                    },
                    enabled = parking != null && !isSaving,
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text("Navigate to My Car")
                }

                if (parking != null) {
                    TextButton(
                        onClick = { showClearDialog = true },
                        enabled = !isLocating && !isSaving,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear Parking Location")
                    }
                }

                if (isLocating) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text("Waiting for a GPS fix...",
                        style = MaterialTheme.typography.bodySmall)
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
                "GPS saves your current position to SQLite. " +
                    "Compass direction and live distance are not connected yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    // CLEAR SAVED LOCATION
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isSaving) showClearDialog = false
            },
            title = { Text("Clear Parking Location?") },
            text = { Text("Delete this saved location from SQLite?") },
            confirmButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        isSaving = true
                        scope.launch {
                            try {
                                parking?.parkingId?.let { id ->
                                    withContext(Dispatchers.IO) {
                                        deleteParking(context, id)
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
                ) { Text("Clear") }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = { showClearDialog = false }
                ) { Text("Cancel") }
            }
        )
    }
}

// SQLITE FUNCTIONS
private fun getVehicleId(context: Context): Long {
    val prefs = context.getSharedPreferences("autocare_setup", Context.MODE_PRIVATE)
    val id = prefs.getLong("vehicle_id", -1L)
    require(id > 0) { "No registered vehicle found." }
    return id
}

private fun saveParking(context: Context, location: Location) {
    val helper = DatabaseHelper(context)
    try {
        val values = ContentValues().apply {
            put("vehicleId", getVehicleId(context))
            put("latitude", location.latitude)
            put("longitude", location.longitude)
            if (location.hasAccuracy()) {
                put("accuracyMetres", location.accuracy)
            } else {
                putNull("accuracyMetres")
            }
            put("savedAt", System.currentTimeMillis())
        }
        helper.writableDatabase.insertOrThrow("parking_locations", null, values)
    } finally {
        helper.close()
    }
}

private fun loadParking(context: Context): SavedParking? {
    val helper = DatabaseHelper(context)
    try {
        helper.readableDatabase.query(
            "parking_locations",
            arrayOf("parkingId", "latitude", "longitude", "accuracyMetres", "savedAt"),
            "vehicleId = ?",
            arrayOf(getVehicleId(context).toString()),
            null, null, "savedAt DESC, parkingId DESC", "1"
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return SavedParking(
                    parkingId = cursor.getLong(0),
                    latitude = cursor.getDouble(1),
                    longitude = cursor.getDouble(2),
                    accuracyMetres = if (cursor.isNull(3)) null else cursor.getFloat(3),
                    savedAt = cursor.getLong(4)
                )
            }
        }
        return null
    } finally {
        helper.close()
    }
}

private fun deleteParking(context: Context, parkingId: Long) {
    val helper = DatabaseHelper(context)
    try {
        helper.writableDatabase.delete(
            "parking_locations",
            "parkingId = ? AND vehicleId = ?",
            arrayOf(parkingId.toString(), getVehicleId(context).toString())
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
