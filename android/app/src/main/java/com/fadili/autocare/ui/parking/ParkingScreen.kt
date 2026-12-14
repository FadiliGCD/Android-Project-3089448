package com.fadili.autocare.ui.parking

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.hardware.GeomagneticField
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
import com.fadili.autocare.sensors.compass.CompassTracker
import com.fadili.autocare.sensors.location.GpsTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// DATA MODEL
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

    // Two GPS trackers: one to save the car, one to find it.
    val saveGps = remember(context) { GpsTracker(context) }
    val liveGps = remember(context) { GpsTracker(context) }
    val compass = remember(context) { CompassTracker(context) }

    var parking by remember { mutableStateOf<SavedParking?>(null) }
    var currentLocation by remember { mutableStateOf<Location?>(null) }
    var magneticHeading by remember { mutableFloatStateOf(0f) }
    var headingReceived by remember { mutableStateOf(false) }
    var compassAvailable by remember { mutableStateOf(false) }
    var locationStatus by remember { mutableStateOf("Waiting for GPS") }
    var permissionGranted by remember { mutableStateOf(saveGps.hasPermission()) }

    var isLocating by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // LOAD PARKING LOCATION FROM SQLITE
    LaunchedEffect(Unit) {
        try {
            parking = withContext(Dispatchers.IO) { loadParking(context) }
        } catch (e: Exception) {
            error = e.message ?: "Could not load parking location."
        }
    }

    // COMPASS SENSOR
    DisposableEffect(compass) {
        compassAvailable = compass.startTracking { heading ->
            magneticHeading = heading
            headingReceived = true
        }
        onDispose { compass.stopTracking() }
    }

    // LIVE GPS: TRACK THE USER'S LOCATION
    DisposableEffect(parking?.parkingId, permissionGranted, liveGps) {
        if (parking != null && permissionGranted && liveGps.hasPermission()) {
            locationStatus = "Waiting for GPS"
            liveGps.startTracking(
                onLocation = { location ->
                    if (!location.hasAccuracy() || location.accuracy <= 100f) {
                        currentLocation = Location(location)
                        locationStatus = "GPS connected"
                    } else {
                        locationStatus = "Waiting for better GPS accuracy"
                    }
                },
                onError = { message ->
                    locationStatus = message
                }
            )
        } else {
            currentLocation = null
            locationStatus = if (!permissionGranted) {
                "Location permission required"
            } else {
                "No parking location saved"
            }
        }
        onDispose { liveGps.stopTracking() }
    }

    // STOP PARKING CAPTURE WHEN SCREEN CLOSES
    DisposableEffect(saveGps) {
        onDispose { saveGps.stopTracking() }
    }

    // GPS TIMEOUT
    LaunchedEffect(isLocating) {
        if (isLocating) {
            delay(25000)
            if (isLocating) {
                saveGps.stopTracking()
                isLocating = false
                error = "GPS timed out. Check that location services are enabled."
            }
        }
    }

    // SAVE CURRENT GPS POSITION
    fun startGps() {
        error = null

        if (!saveGps.hasPermission()) {
            permissionGranted = false
            error = "Precise location permission is required."
            return
        }

        permissionGranted = true
        isLocating = true

        saveGps.startTracking(
            onLocation = { location ->
                if (isLocating) {
                    if (location.hasAccuracy() && location.accuracy > 100f) {
                        error = "Waiting for a more accurate GPS location..."
                    } else {
                        saveGps.stopTracking()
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
                                currentLocation = Location(location)
                                error = null
                            } catch (e: Exception) {
                                error = e.message ?: "Could not save parking location."
                            } finally {
                                isSaving = false
                            }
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

    // REQUEST LOCATION PERMISSION
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        permissionGranted =
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true

        if (permissionGranted) {
            startGps()
        } else {
            error = "Allow precise location to save your car's position."
        }
    }

    // CALCULATE DISTANCE AND DIRECTION
    val saved = parking
    val current = currentLocation

    var distanceText = "— m"
    var directionText = "—"

    if (saved != null && current != null) {
        val carLocation = Location("saved_car").apply {
            latitude = saved.latitude
            longitude = saved.longitude
        }

        val distance = current.distanceTo(carLocation)

        distanceText = if (distance >= 1000f) {
            String.format(Locale.US, "%.2f km", distance / 1000f)
        } else {
            String.format(Locale.US, "%.0f m", distance)
        }

        if (distance < 10f) {
            directionText = "Nearby"
        } else if (compassAvailable && headingReceived) {
            // Convert the compass heading from magnetic to true north.
            val field = GeomagneticField(
                current.latitude.toFloat(),
                current.longitude.toFloat(),
                current.altitude.toFloat(),
                System.currentTimeMillis()
            )

            val trueHeading = (magneticHeading + field.declination + 360f) % 360f
            val bearingToCar = (current.bearingTo(carLocation) + 360f) % 360f
            val turnAngle = (bearingToCar - trueHeading + 540f) % 360f - 180f

            directionText = when {
                turnAngle > 15f -> "↗ ${turnAngle.toInt()}°"
                turnAngle < -15f -> "↖ ${-turnAngle.toInt()}°"
                else -> "↑ Ahead"
            }
        }
    }

    // MAIN UI
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // HEADER
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Find My Car",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Never forget where you parked.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                        Text(
                            "MAP",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Parking Map",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            "Open your saved vehicle position in Maps.",
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }
        }

        // SAVED PARKING INFORMATION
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

                    val stored = parking
                    if (stored != null) {
                        Text("Latitude: ${stored.latitude}")
                        Text("Longitude: ${stored.longitude}")
                        HorizontalDivider()

                        ParkingInfoField(
                            "Saved at",
                            SimpleDateFormat(
                                "dd MMM yyyy, HH:mm",
                                Locale.getDefault()
                            ).format(Date(stored.savedAt))
                        )
                        ParkingInfoField(
                            "GPS accuracy",
                            stored.accuracyMetres?.let {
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

        // DIRECTION AND DISTANCE
        item {
            Text(
                "FIND YOUR VEHICLE",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ParkingMetricCard(
                    "DIRECTION", directionText,
                    "Turn towards car", Modifier.weight(1f)
                )
                ParkingMetricCard(
                    "DISTANCE", distanceText,
                    "Straight-line distance", Modifier.weight(1f)
                )
            }
        }

        // PARKING CONTROLS
        item {
            Text(
                "PARKING CONTROLS",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        if (saveGps.hasPermission()) {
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
                        parking?.let { stored ->
                            val uri = Uri.parse(
                                "geo:0,0?q=${stored.latitude},${stored.longitude}(My%20Car)"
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
                    Text(
                        "Waiting for a GPS fix...",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // SENSOR STATUS
        item {
            Text(
                text = "GPS: $locationStatus\n" +
                    "Compass: ${if (compassAvailable && headingReceived) "Active" else "Unavailable or waiting"}\n" +
                    "Point the top of your phone towards your car.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (error != null) {
            item {
                Text(
                    error.orEmpty(),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }

    // CLEAR PARKING CONFIRMATION
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isSaving) showClearDialog = false
            },
            title = { Text("Clear Parking Location?") },
            text = { Text("Remove the saved parking location from SQLite?") },
            confirmButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        isSaving = true
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    clearParking(context)
                                }
                                parking = null
                                currentLocation = null
                                showClearDialog = false
                                error = null
                            } catch (e: Exception) {
                                error = e.message ?: "Could not clear location."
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

// SQLITE OPERATIONS
private fun getVehicleId(context: Context): Long {
    val prefs = context.getSharedPreferences(
        "autocare_setup", Context.MODE_PRIVATE
    )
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
        helper.writableDatabase.insertOrThrow(
            "parking_locations", null, values
        )
    } finally {
        helper.close()
    }
}

private fun loadParking(context: Context): SavedParking? {
    val helper = DatabaseHelper(context)
    try {
        helper.readableDatabase.query(
            "parking_locations",
            arrayOf(
                "parkingId", "latitude", "longitude",
                "accuracyMetres", "savedAt"
            ),
            "vehicleId = ?",
            arrayOf(getVehicleId(context).toString()),
            null, null, "savedAt DESC, parkingId DESC", "1"
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return SavedParking(
                    parkingId = cursor.getLong(0),
                    latitude = cursor.getDouble(1),
                    longitude = cursor.getDouble(2),
                    accuracyMetres = if (cursor.isNull(3)) {
                        null
                    } else {
                        cursor.getFloat(3)
                    },
                    savedAt = cursor.getLong(4)
                )
            }
        }
        return null
    } finally {
        helper.close()
    }
}

// Clear all saved positions for this vehicle, including older entries.
private fun clearParking(context: Context) {
    val helper = DatabaseHelper(context)
    try {
        helper.writableDatabase.delete(
            "parking_locations",
            "vehicleId = ?",
            arrayOf(getVehicleId(context).toString())
        )
    } finally {
        helper.close()
    }
}

// REUSABLE UI
@Composable
private fun ParkingInfoField(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
