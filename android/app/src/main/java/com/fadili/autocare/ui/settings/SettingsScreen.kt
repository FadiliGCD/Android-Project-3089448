package com.fadili.autocare.ui.settings

import android.content.ContentValues
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fadili.autocare.database.DatabaseHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

// DATA MODEL
private data class SettingsData(
    val userName: String = "",
    val make: String = "",
    val model: String = "",
    val year: String = "",
    val registration: String = "",
    val mileage: String = ""
)

// MAIN SETTINGS SCREEN
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var settings by remember { mutableStateOf(SettingsData()) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showVehicleDialog by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    // Retrieve information from SQLite when the screen opens.
    LaunchedEffect(Unit) {
        try {
            settings = withContext(Dispatchers.IO) {
                readSettings(context)
            }
        } catch (e: Exception) {
            error = e.message ?: "Could not load settings."
        } finally {
            isLoading = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Settings", style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold)
                Text("Manage your profile and vehicle information.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (isLoading) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        if (error != null) {
            item {
                Text("Database error: $error",
                    color = MaterialTheme.colorScheme.error)
            }
        }

        // PROFILE CARD
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SettingsCardHeader("MY PROFILE", !isLoading) {
                        showProfileDialog = true
                    }
                    SettingsField("Full name", settings.userName.ifBlank { "Not provided" })
                }
            }
        }

        // VEHICLE CARD
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SettingsCardHeader("MY VEHICLE", !isLoading) {
                        showVehicleDialog = true
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsField("Make", settings.make.ifBlank { "—" },
                            Modifier.weight(1f))
                        SettingsField("Model", settings.model.ifBlank { "—" },
                            Modifier.weight(1f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsField("Year", settings.year.ifBlank { "—" },
                            Modifier.weight(1f))
                        SettingsField("Registration",
                            settings.registration.ifBlank { "—" },
                            Modifier.weight(1f))
                    }

                    HorizontalDivider()
                    SettingsField(
                        "Current mileage",
                        if (settings.mileage.isBlank()) "— km"
                        else "${settings.mileage} km"
                    )
                }
            }
        }

        // ABOUT CARD
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("ABOUT AUTOCARE",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold)

                    Text("AutoCare helps you manage vehicle maintenance, fuel " +
                        "expenses, driving sessions and parking locations.")

                    HorizontalDivider()
                    SettingsField("Application version", "1.0 (Development)")
                    SettingsField("Data storage", "SQLite (Local device)")
                }
            }
        }
    }

    // EDIT PROFILE
    if (showProfileDialog) {
        EditProfileDialog(
            currentName = settings.userName,
            saving = isSaving,
            onDismiss = { if (!isSaving) showProfileDialog = false },
            onSave = { updatedName ->
                isSaving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            updateProfile(context, updatedName)
                        }
                        settings = settings.copy(userName = updatedName)
                        showProfileDialog = false
                        error = null
                    } catch (e: Exception) {
                        error = e.message ?: "Could not update profile."
                        showProfileDialog = false
                    } finally {
                        isSaving = false
                    }
                }
            }
        )
    }

    // EDIT VEHICLE
    if (showVehicleDialog) {
        EditVehicleDialog(
            settings = settings,
            saving = isSaving,
            onDismiss = { if (!isSaving) showVehicleDialog = false },
            onSave = { updatedVehicle ->
                isSaving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            updateVehicle(context, updatedVehicle)
                        }
                        settings = updatedVehicle
                        showVehicleDialog = false
                        error = null
                    } catch (e: Exception) {
                        error = e.message ?: "Could not update vehicle."
                        showVehicleDialog = false
                    } finally {
                        isSaving = false
                    }
                }
            }
        )
    }
}

// SQLITE: GET SAVED IDS
private fun getSavedIds(context: Context): Pair<Long, Long> {
    val prefs = context.getSharedPreferences(
        "autocare_setup", Context.MODE_PRIVATE
    )
    val userId = prefs.getLong("user_id", -1L)
    val vehicleId = prefs.getLong("vehicle_id", -1L)

    require(userId > 0 && vehicleId > 0) {
        "No user or vehicle registered. Complete onboarding first."
    }
    return Pair(userId, vehicleId)
}

// SQLITE: READ PROFILE AND VEHICLE
private fun readSettings(context: Context): SettingsData {
    val (userId, vehicleId) = getSavedIds(context)
    val helper = DatabaseHelper(context)

    try {
        val sql = """
            SELECT u.fullName, v.make, v.model, v.year,
                   v.registration, v.mileage
            FROM user_profiles u
            INNER JOIN vehicles v ON u.userId = v.userId
            WHERE u.userId = ? AND v.vehicleId = ?
            LIMIT 1
        """.trimIndent()

        helper.readableDatabase.rawQuery(
            sql, arrayOf(userId.toString(), vehicleId.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return SettingsData(
                    userName = cursor.getString(0),
                    make = cursor.getString(1),
                    model = cursor.getString(2),
                    year = cursor.getInt(3).toString(),
                    registration = cursor.getString(4),
                    mileage = cursor.getInt(5).toString()
                )
            }
        }
        throw IllegalStateException("Profile or vehicle not found in SQLite.")
    } finally {
        helper.close()
    }
}

// SQLITE: UPDATE USER NAME
private fun updateProfile(context: Context, name: String) {
    val (userId, _) = getSavedIds(context)
    val helper = DatabaseHelper(context)

    try {
        val values = ContentValues().apply {
            put("fullName", name)
        }
        val count = helper.writableDatabase.update(
            "user_profiles",
            values,
            "userId = ?",
            arrayOf(userId.toString())
        )
        check(count == 1) { "User profile was not found." }
    } finally {
        helper.close()
    }
}

// SQLITE: UPDATE VEHICLE
private fun updateVehicle(context: Context, vehicle: SettingsData) {
    val (userId, vehicleId) = getSavedIds(context)
    val helper = DatabaseHelper(context)

    try {
        val values = ContentValues().apply {
            put("make", vehicle.make)
            put("model", vehicle.model)
            put("year", vehicle.year.toInt())
            put("registration", vehicle.registration)
            put("mileage", vehicle.mileage.toInt())
        }

        val count = helper.writableDatabase.update(
            "vehicles",
            values,
            "vehicleId = ? AND userId = ?",
            arrayOf(vehicleId.toString(), userId.toString())
        )
        check(count == 1) { "Vehicle was not found." }
    } finally {
        helper.close()
    }
}

// REUSABLE UI
@Composable
private fun SettingsCardHeader(
    title: String,
    enabled: Boolean,
    onEdit: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold)
        TextButton(onClick = onEdit, enabled = enabled) { Text("Edit") }
    }
}

@Composable
private fun SettingsField(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium)
    }
}

// EDIT PROFILE DIALOG
@Composable
private fun EditProfileDialog(
    currentName: String,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember(currentName) { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Full name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && !saving,
                onClick = { onSave(name.trim()) }
            ) { Text(if (saving) "Saving..." else "Save") }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// EDIT VEHICLE DIALOG
@Composable
private fun EditVehicleDialog(
    settings: SettingsData,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (SettingsData) -> Unit
) {
    var make by remember { mutableStateOf(settings.make) }
    var model by remember { mutableStateOf(settings.model) }
    var year by remember { mutableStateOf(settings.year) }
    var registration by remember { mutableStateOf(settings.registration) }
    var mileage by remember { mutableStateOf(settings.mileage) }

    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    val validYear = year.toIntOrNull()?.let {
        it in 1886..(currentYear + 1)
    } == true
    val validMileage = mileage.toIntOrNull()?.let { it >= 0 } == true
    val canSave = make.isNotBlank() && model.isNotBlank() &&
        validYear && registration.isNotBlank() && validMileage

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Vehicle") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = make, onValueChange = { make = it },
                    label = { Text("Make") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model, onValueChange = { model = it },
                    label = { Text("Model") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = year,
                    onValueChange = { year = it.filter(Char::isDigit).take(4) },
                    label = { Text("Year") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = year.isNotBlank() && !validYear,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = registration, onValueChange = { registration = it },
                    label = { Text("Registration") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mileage,
                    onValueChange = {
                        mileage = it.filter(Char::isDigit).take(9)
                    },
                    label = { Text("Mileage (km)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = mileage.isNotBlank() && !validMileage,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave && !saving,
                onClick = {
                    onSave(settings.copy(
                        make = make.trim(),
                        model = model.trim(),
                        year = year,
                        registration = registration.trim(),
                        mileage = mileage
                    ))
                }
            ) { Text(if (saving) "Saving..." else "Save") }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text("Cancel") }
        }
    )
}
