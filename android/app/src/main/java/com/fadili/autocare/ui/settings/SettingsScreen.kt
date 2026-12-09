
package com.fadili.autocare.ui.settings

import android.content.Context
import android.content.SharedPreferences

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material3.*

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp

// DATA MODEL *********************************************

private data class SettingsData(
    val userName: String = "",
    val make: String = "",
    val model: String = "",
    val year: String = "",
    val registration: String = "",
    val mileage: String = ""
)

// READ SAVED SETTINGS ***********************************

private fun readSettings(
    prefs: SharedPreferences
): SettingsData {

    val saved = prefs.all

    return SettingsData(
        userName = saved["user_name"]?.toString().orEmpty(),
        make = saved["vehicle_make"]?.toString().orEmpty(),
        model = saved["vehicle_model"]?.toString().orEmpty(),
        year = saved["vehicle_year"]?.toString().orEmpty(),
        registration = saved["vehicle_registration"]?.toString().orEmpty(),
        mileage = saved["vehicle_mileage"]?.toString().orEmpty()
    )
}

// PRESERVE EXISTING PREF VALUE TYPE **********************

// Some onboarding fields may have been stored as Int
// rather than String. Preserve that representation.
private fun SharedPreferences.Editor.putNumericSetting(
    prefs: SharedPreferences,
    key: String,
    value: Int
): SharedPreferences.Editor {

    return when (prefs.all[key]) {
        is Int -> putInt(key, value)
        is Long -> putLong(key, value.toLong())
        else -> putString(key, value.toString())
    }
}

// MAIN SETTINGS SCREEN **********************************

@Composable
fun SettingsScreen() {

    val context = LocalContext.current

    val prefs = remember(context) {
        context.getSharedPreferences(
            "autocare_setup",
            Context.MODE_PRIVATE
        )
    }

    var settings by remember(prefs) {
        mutableStateOf(readSettings(prefs))
    }

    var showProfileDialog by remember {
        mutableStateOf(false)
    }

    var showVehicleDialog by remember {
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
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {

        // HEADER ****************************************
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Manage your profile and vehicle information.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // PROFILE CARD **********************************
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {

                    SettingsCardHeader(
                        title = "MY PROFILE",
                        onEdit = { showProfileDialog = true }
                    )

                    SettingsField(
                        label = "Full name",
                        value = settings.userName.ifBlank {
                            "Not provided"
                        }
                    )
                }
            }
        }

        // VEHICLE CARD **********************************
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    SettingsCardHeader(
                        title = "MY VEHICLE",
                        onEdit = { showVehicleDialog = true }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        SettingsField(
                            label = "Make",
                            value = settings.make.ifBlank { "—" },
                            modifier = Modifier.weight(1f)
                        )

                        SettingsField(
                            label = "Model",
                            value = settings.model.ifBlank { "—" },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        SettingsField(
                            label = "Year",
                            value = settings.year.ifBlank { "—" },
                            modifier = Modifier.weight(1f)
                        )

                        SettingsField(
                            label = "Registration",
                            value = settings.registration.ifBlank { "—" },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider()

                    SettingsField(
                        label = "Current mileage",
                        value = if (settings.mileage.isBlank())
                            "— km"
                        else
                            "${settings.mileage} km"
                    )
                }
            }
        }

        // ABOUT CARD ************************************
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {

                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    Text(
                        text = "ABOUT AUTOCARE",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "AutoCare helps you manage vehicle maintenance, fuel expenses, driving sessions and parking locations.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    HorizontalDivider()

                    SettingsField(
                        label = "Application version",
                        value = "1.0 (Development)"
                    )

                    SettingsField(
                        label = "Data storage",
                        value = "Local device storage"
                    )
                }
            }
        }
    }

    // EDIT PROFILE DIALOG *******************************
    if (showProfileDialog) {

        EditProfileDialog(
            currentName = settings.userName,

            onDismiss = {
                showProfileDialog = false
            },

            onSave = { updatedName ->

                prefs.edit()
                    .putString("user_name", updatedName)
                    .apply()

                settings = readSettings(prefs)
                showProfileDialog = false
            }
        )
    }

    // EDIT VEHICLE DIALOG *******************************
    if (showVehicleDialog) {

        EditVehicleDialog(
            settings = settings,

            onDismiss = {
                showVehicleDialog = false
            },

            onSave = { updatedVehicle ->

                prefs.edit()
                    .putString(
                        "vehicle_make",
                        updatedVehicle.make
                    )
                    .putString(
                        "vehicle_model",
                        updatedVehicle.model
                    )
                    .putNumericSetting(
                        prefs,
                        "vehicle_year",
                        updatedVehicle.year.toInt()
                    )
                    .putString(
                        "vehicle_registration",
                        updatedVehicle.registration
                    )
                    .putNumericSetting(
                        prefs,
                        "vehicle_mileage",
                        updatedVehicle.mileage.toInt()
                    )
                    .apply()

                settings = readSettings(prefs)
                showVehicleDialog = false
            }
        )
    }
}

// CARD HEADER ********************************************

@Composable
private fun SettingsCardHeader(
    title: String,
    onEdit: () -> Unit
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {

        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )

        TextButton(onClick = onEdit) {
            Text("Edit")
        }
    }
}

// REUSABLE FIELD *****************************************

@Composable
private fun SettingsField(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
    }
}

// EDIT PROFILE *******************************************

@Composable
private fun EditProfileDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {

    var name by remember(currentName) {
        mutableStateOf(currentName)
    }

    AlertDialog(
        onDismissRequest = onDismiss,

        title = {
            Text("Edit Profile")
        },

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
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(name.trim())
                }
            ) {
                Text("Save")
            }
        },

        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

// EDIT VEHICLE *******************************************

@Composable
private fun EditVehicleDialog(
    settings: SettingsData,
    onDismiss: () -> Unit,
    onSave: (SettingsData) -> Unit
) {

    var make by remember {
        mutableStateOf(settings.make)
    }

    var model by remember {
        mutableStateOf(settings.model)
    }

    var year by remember {
        mutableStateOf(settings.year)
    }

    var registration by remember {
        mutableStateOf(settings.registration)
    }

    var mileage by remember {
        mutableStateOf(settings.mileage)
    }

    val validYear = year.toIntOrNull()?.let {
        it in 1886..2100
    } == true

    val validMileage = mileage.toIntOrNull()?.let {
        it >= 0
    } == true

    val canSave =
        make.isNotBlank() &&
        model.isNotBlank() &&
        validYear &&
        registration.isNotBlank() &&
        validMileage

    AlertDialog(
        onDismissRequest = onDismiss,

        title = {
            Text("Edit Vehicle")
        },

        text = {

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                OutlinedTextField(
                    value = make,
                    onValueChange = { make = it },
                    label = { Text("Make") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = year,
                    onValueChange = { year = it },
                    label = { Text("Year") },
                    isError = year.isNotBlank() && !validYear,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = registration,
                    onValueChange = { registration = it },
                    label = { Text("Registration") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = mileage,
                    onValueChange = { mileage = it },
                    label = { Text("Mileage (km)") },
                    isError = mileage.isNotBlank() && !validMileage,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },

        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {

                    onSave(
                        settings.copy(
                            make = make.trim(),
                            model = model.trim(),
                            year = year.trim(),
                            registration = registration.trim(),
                            mileage = mileage.trim()
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },

        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
