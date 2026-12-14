package com.fadili.autocare.ui.driving

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.location.Location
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
import java.util.Locale
import com.fadili.autocare.sensors.motion.MotionTracker

private data class RoutePoint(
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long
)

private data class MotionSample(
    val acceleration: Double,
    val timestamp: Long
)

@Composable
fun DrivingScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    //initialize gps sensors
    val gps = remember(context) { GpsTracker(context) }
    //initialize motion sensors
    val motionTracker = remember(context) { MotionTracker(context) }
    val motionEvents = remember { mutableStateListOf<MotionSample>() }
    var motionStatus by remember { mutableStateOf("Not started") }

    var tripStatus by remember { mutableStateOf("READY") }
    var startTime by remember { mutableLongStateOf(0L) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var speedKmh by remember { mutableDoubleStateOf(0.0) }
    var maxSpeedKmh by remember { mutableDoubleStateOf(0.0) }
    var distanceKm by remember { mutableDoubleStateOf(0.0) }
    var lastLocation by remember { mutableStateOf<Location?>(null) }
    var gpsStatus by remember { mutableStateOf("GPS not started") }

    val routePoints = remember { mutableStateListOf<RoutePoint>() }

    var showEndDialog by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    fun beginJourney() {
        startTime = System.currentTimeMillis()
        elapsedSeconds = 0
        speedKmh = 0.0
        maxSpeedKmh = 0.0
        distanceKm = 0.0
        lastLocation = null
        routePoints.clear() // reset for each journey
        motionEvents.clear() // ""
        error = null
        message = null
        tripStatus = "RUNNING"
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            beginJourney()
        } else {
            error = "Precise location permission is required for Driving Mode."
        }
    }

    // Timer only runs while the journey is active.
    LaunchedEffect(tripStatus) {
        while (tripStatus == "RUNNING") {
            delay(1000)
            if (tripStatus == "RUNNING") elapsedSeconds++
        }
    }

    // Start/stop GPS automatically when the journey status changes.
    DisposableEffect(tripStatus, gps) {
        if (tripStatus == "RUNNING") {
            gpsStatus = "Waiting for GPS location..."

            gps.startTracking(
                onLocation = { location ->
                    if (tripStatus == "RUNNING") {
                        if (location.hasAccuracy() && location.accuracy > 50f) {
                            gpsStatus = "Waiting for a more accurate GPS fix..."
                        } else {
                            gpsStatus = "GPS connected"

                            val previous = lastLocation
                            if (previous != null) {
                                val metres = previous.distanceTo(location)
                                val seconds = (location.elapsedRealtimeNanos -
                                    previous.elapsedRealtimeNanos) / 1_000_000_000.0

                                // Ignore GPS jitter and implausible jumps.
                                if (metres >= 3f && seconds > 0 &&
                                    metres / seconds <= 70.0) {
                                    distanceKm += metres / 1000.0
                                    lastLocation = Location(location)

                                    routePoints.add(RoutePoint(
                                        location.latitude,
                                        location.longitude,
                                        location.time
                                    ))
                                }
                            } else {
                                lastLocation = Location(location)
                                routePoints.add(RoutePoint(
                                    location.latitude,
                                    location.longitude,
                                    location.time
                                ))
                            }

                            // Speed reported directly by the GPS device.
                            speedKmh = if (location.hasSpeed()) {
                                (location.speed.toDouble() * 3.6).coerceAtLeast(0.0)
                            } else {
                                0.0
                            }

                            if (speedKmh > maxSpeedKmh) {
                                maxSpeedKmh = speedKmh
                            }
                        }
                    }
                },
                onError = { reason ->
                    gpsStatus = reason
                    error = reason
                    tripStatus = "PAUSED"
                }
            )
        } else {
            gps.stopTracking()
            speedKmh = 0.0
            lastLocation = null
            if (tripStatus == "PAUSED") gpsStatus = "GPS paused"
        }

        onDispose { gps.stopTracking() }
    }
    
    // ACCELEROMETER TRACKING
    DisposableEffect(tripStatus, motionTracker) {
        if (tripStatus == "RUNNING") {
            val started = motionTracker.startTracking { acceleration, timestamp ->
                motionEvents.add(MotionSample(acceleration, timestamp))
            }
            motionStatus = if (started) "Monitoring movement"
                        else "Accelerometer unavailable"
        } else {
            motionTracker.stopTracking()
            motionStatus = if (tripStatus == "PAUSED") "Paused" else "Not started"
        }

        onDispose {
            motionTracker.stopTracking()
        }
    }

    val formattedDuration = formatDuration(elapsedSeconds)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Driving Mode",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold)
                Text("Monitor your journey in real time.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Status: ${tripStatus.lowercase().replaceFirstChar { it.uppercase() }}",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge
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
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("MAP", style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary)
                        Text("Journey Map", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Route points are recorded. Map display will be added later.",
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // SPEEDOMETER
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("CURRENT SPEED",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            String.format(Locale.US, "%.0f", speedKmh),
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("km/h", modifier = Modifier.padding(bottom = 10.dp))
                    }
                    Text(gpsStatus, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // JOURNEY STATISTICS
        item {
            Text("JOURNEY STATISTICS",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DrivingStatCard(
                        "DISTANCE",
                        String.format(Locale.US, "%.2f", distanceKm),
                        "km", Modifier.weight(1f)
                    )
                    DrivingStatCard(
                        "DURATION", formattedDuration,
                        "active time", Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DrivingStatCard(
                        "MAX SPEED",
                        String.format(Locale.US, "%.0f", maxSpeedKmh),
                        "km/h", Modifier.weight(1f)
                    )
                    DrivingStatCard(
                        "MOTION EVENTS", motionEvents.size.toString(),
                        "detected", Modifier.weight(1f)
                    )
                    Text(
                        text = "Accelerometer: $motionStatus",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // JOURNEY CONTROLS
        item {
            Text("JOURNEY CONTROLS",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold)
        }

        item {
            when (tripStatus) {
                "READY" -> Button(
                    onClick = {
                        if (gps.hasPermission()) beginJourney()
                        else permissionLauncher.launch(arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ))
                    },
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) { Text("Start Driving") }

                "RUNNING" -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { tripStatus = "PAUSED" },
                        modifier = Modifier.weight(1f).height(54.dp)
                    ) { Text("Pause") }

                    Button(
                        onClick = {
                            tripStatus = "PAUSED"
                            showEndDialog = true
                        },
                        modifier = Modifier.weight(1f).height(54.dp)
                    ) { Text("End Journey") }
                }

                "PAUSED" -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = {
                            error = null
                            tripStatus = "RUNNING"
                        },
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f).height(54.dp)
                    ) { Text("Resume") }

                    Button(
                        onClick = { showEndDialog = true },
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f).height(54.dp)
                    ) { Text("End Journey") }
                }
            }
        }

        if (error != null) {
            item { Text(error.orEmpty(), color = MaterialTheme.colorScheme.error) }
        }
        if (message != null) {
            item { Text(message.orEmpty(), color = MaterialTheme.colorScheme.primary) }
        }

        item {
            Text(
                "GPS tracks speed and distance while Driving Mode is open. " +
                    "The accelerometer and live map will be added later.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }

    // SAVE JOURNEY CONFIRMATION
    if (showEndDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isSaving) showEndDialog = false
            },
            title = { Text("End Journey?") },
            text = {
                Text(
                    "Duration: $formattedDuration\n" +
                    "Distance: ${String.format(Locale.US, "%.2f", distanceKm)} km\n" +
                    "GPS points: ${routePoints.size}\n\n" +
                    "Save this journey to SQLite?"
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = {
                        isSaving = true
                        error = null
                        val pointsToSave = routePoints.toList()
                        val eventsToSave = motionEvents.toList()

                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) {
                                    saveDrivingSession(
                                        context = context,
                                        startTime = startTime,
                                        endTime = System.currentTimeMillis(),
                                        durationSeconds = elapsedSeconds.toLong(),
                                        distanceKm = distanceKm,
                                        maxSpeedKmh = maxSpeedKmh,
                                        points = pointsToSave,
                                        events = eventsToSave
                                    )
                                }

                                tripStatus = "READY"
                                startTime = 0L
                                elapsedSeconds = 0
                                speedKmh = 0.0
                                maxSpeedKmh = 0.0
                                distanceKm = 0.0
                                routePoints.clear()
                                motionEvents.clear()
                                showEndDialog = false
                                message = "Journey saved successfully."
                            } catch (e: Exception) {
                                error = e.message ?: "Could not save journey."
                                showEndDialog = false
                            } finally {
                                isSaving = false
                            }
                        }
                    }
                ) { Text(if (isSaving) "Saving..." else "Save Journey") }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSaving,
                    onClick = { showEndDialog = false }
                ) { Text("Cancel") }
            }
        )
    }
}


// SQLITE: SAVE JOURNEY, GPS ROUTE AND MOTION EVENTS
private fun saveDrivingSession(
    context: Context,
    startTime: Long,
    endTime: Long,
    durationSeconds: Long,
    distanceKm: Double,
    maxSpeedKmh: Double,
    points: List<RoutePoint>,
    events: List<MotionSample>
) {
    val prefs = context.getSharedPreferences("autocare_setup", Context.MODE_PRIVATE)
    val vehicleId = prefs.getLong("vehicle_id", -1L)
    require(vehicleId > 0) { "No registered vehicle found." }

    val helper = DatabaseHelper(context)
    try {
        val db = helper.writableDatabase
        db.beginTransaction()

        try {
            // 1. Save driving session
            val sessionValues = ContentValues().apply {
                put("vehicleId", vehicleId)
                put("startTime", startTime)
                put("endTime", endTime)
                put("durationSeconds", durationSeconds)
                put("distanceKm", distanceKm)
                put("maxSpeedKmh", maxSpeedKmh)
            }

            val sessionId = db.insertOrThrow(
                "driving_sessions", null, sessionValues
            )

            // 2. Save GPS route points
            points.forEach { point ->
                val values = ContentValues().apply {
                    put("sessionId", sessionId)
                    put("latitude", point.latitude)
                    put("longitude", point.longitude)
                    put("timestamp", point.timestamp)
                }
                db.insertOrThrow("driving_route_points", null, values)
            }

            // 3. Save accelerometer events
            events.forEach { event ->
                val values = ContentValues().apply {
                    put("sessionId", sessionId)
                    put("eventType", "SUDDEN_MOVEMENT")
                    put("acceleration", event.acceleration)
                    put("timestamp", event.timestamp)
                }
                db.insertOrThrow("motion_events", null, values)
            }

            // All inserts succeeded
            db.setTransactionSuccessful()

        } finally {
            db.endTransaction()
        }

    } finally {
        helper.close()
    }
}


// SMALL REUSABLE UI
@Composable
private fun DrivingStatCard(
    title: String,
    value: String,
    unit: String,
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
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary)
            Text(unit, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun formatDuration(totalSeconds: Int): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%02d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
}
