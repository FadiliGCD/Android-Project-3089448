package com.fadili.autocare.ui.onboarding

import android.content.ContentValues
import android.content.Intent
import android.os.Bundle

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll

import androidx.compose.material3.*

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

import com.fadili.autocare.MainActivity
import com.fadili.autocare.database.DatabaseHelper
import com.fadili.autocare.ui.theme.AutoCareTheme

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import java.util.Calendar


class OnboardingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {

            AutoCareTheme {

                val scope = rememberCoroutineScope()

                var isSaving by remember {
                    mutableStateOf(false)
                }

                var saveError by remember {
                    mutableStateOf<String?>(null)
                }

                OnboardingScreen(
                    isSaving = isSaving,
                    saveError = saveError,

                    onComplete = {
                        name, make, model, year,
                        registration, mileage ->

                        if (!isSaving) {

                            isSaving = true
                            saveError = null

                            scope.launch {

                                try {

                                    // Save user and vehicle using SQLite
                                    val userIdAndVehicleId =
                                        withContext(Dispatchers.IO) {
                                            saveProfile(
                                                name,
                                                make,
                                                model,
                                                year,
                                                registration,
                                                mileage
                                            )
                                        }

                                    val userId = userIdAndVehicleId.first
                                    val vehicleId = userIdAndVehicleId.second

                                    // Keep only setup status and IDs
                                    // in SharedPreferences.
                                    val saved = getSharedPreferences(
                                        "autocare_setup",
                                        MODE_PRIVATE
                                    ).edit()
                                        .putBoolean(
                                            "onboarding_complete",
                                            true
                                        )
                                        .putLong("user_id", userId)
                                        .putLong("vehicle_id", vehicleId)
                                        .commit()

                                    if (!saved) {
                                        throw IllegalStateException(
                                            "Could not save setup status."
                                        )
                                    }

                                    // Registration completed:
                                    // open the main application.
                                    val intent = Intent(
                                        this@OnboardingActivity,
                                        MainActivity::class.java
                                    ).apply {

                                        putExtra("USER_NAME", name)

                                        flags =
                                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                            Intent.FLAG_ACTIVITY_CLEAR_TASK
                                    }

                                    startActivity(intent)
                                    finish()

                                } catch (exception: Exception) {

                                    saveError =
                                        exception.message
                                            ?: "Could not save your profile."

                                } finally {

                                    isSaving = false
                                }
                            }
                        }
                    }
                )
            }
        }
    }


    // SAVE PROFILE TO SQLITE ****************************

    private fun saveProfile(
        name: String,
        make: String,
        model: String,
        year: Int,
        registration: String,
        mileage: Int
    ): Pair<Long, Long> {

        val helper = DatabaseHelper(
            applicationContext
        )

        try {

            val db = helper.writableDatabase

            var userId = -1L
            var vehicleId = -1L

            // The profile and vehicle must be saved together.
            db.beginTransaction()

            try {

                // 1. INSERT USER PROFILE *****************

                val userValues = ContentValues().apply {

                    put("fullName", name)
                    putNull("email")
                    putNull("phone")

                    put(
                        "createdAt",
                        System.currentTimeMillis()
                    )
                }

                userId = db.insertOrThrow(
                    "user_profiles",
                    null,
                    userValues
                )


                // 2. INSERT VEHICLE **********************

                val vehicleValues = ContentValues().apply {

                    // Foreign key to user_profiles
                    put("userId", userId)

                    put("make", make)
                    put("model", model)
                    put("year", year)
                    put("registration", registration)
                    put("mileage", mileage)

                    put(
                        "createdAt",
                        System.currentTimeMillis()
                    )
                }

                vehicleId = db.insertOrThrow(
                    "vehicles",
                    null,
                    vehicleValues
                )


                // Both INSERT operations succeeded.
                db.setTransactionSuccessful()

            } finally {

                db.endTransaction()
            }

            return Pair(userId, vehicleId)

        } finally {

            helper.close()
        }
    }
}


// ONBOARDING UI *******************************************

@Composable
private fun OnboardingScreen(

    isSaving: Boolean,

    saveError: String?,

    onComplete: (
        String, String, String,
        Int, String, Int
    ) -> Unit

) {

    var step by rememberSaveable {
        mutableIntStateOf(0)
    }

    var name by rememberSaveable {
        mutableStateOf("")
    }

    var make by rememberSaveable {
        mutableStateOf("")
    }

    var model by rememberSaveable {
        mutableStateOf("")
    }

    var year by rememberSaveable {
        mutableStateOf("")
    }

    var registration by rememberSaveable {
        mutableStateOf("")
    }

    var mileage by rememberSaveable {
        mutableStateOf("")
    }


    // INPUT VALIDATION ***********************************

    val currentYear = Calendar.getInstance()
        .get(Calendar.YEAR)

    val validYear = year.toIntOrNull()
        ?.let {
            it in 1886..(currentYear + 1)
        } == true

    val validMileage = mileage.toIntOrNull()
        ?.let {
            it >= 0
        } == true

    val vehicleValid =
        make.isNotBlank() &&
        model.isNotBlank() &&
        validYear &&
        registration.isNotBlank() &&
        validMileage


    // MAIN UI LAYOUT ************************************

    Scaffold { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(24.dp),

            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            Spacer(Modifier.height(20.dp))

            Text(
                text = "AutoCare",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = if (step == 0)
                    "Create your profile"
                else
                    "Register your vehicle",

                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                text = if (step == 0)
                    "Let's get started with your personal vehicle companion."
                else
                    "Enter the details of your first vehicle."
            )

            LinearProgressIndicator(
                progress = {
                    if (step == 0) 0.5f else 1f
                },
                modifier = Modifier.fillMaxWidth()
            )


            // STEP 1 — USER PROFILE **********************

            if (step == 0) {

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                    },
                    label = {
                        Text("Full name")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        step = 1
                    },
                    enabled = name.isNotBlank() && !isSaving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Continue")
                }

            } else {

                // STEP 2 — VEHICLE REGISTRATION **********

                OutlinedTextField(
                    value = make,
                    onValueChange = {
                        make = it
                    },
                    label = {
                        Text("Vehicle make")
                    },
                    placeholder = {
                        Text("e.g. Volkswagen")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = model,
                    onValueChange = {
                        model = it
                    },
                    label = {
                        Text("Vehicle model")
                    },
                    placeholder = {
                        Text("e.g. Golf")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = year,
                    onValueChange = {
                        year = it.filter(Char::isDigit).take(4)
                    },
                    label = {
                        Text("Year")
                    },
                    isError = year.isNotEmpty() && !validYear,

                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),

                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = registration,
                    onValueChange = {
                        registration = it
                    },
                    label = {
                        Text("Registration number")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = mileage,
                    onValueChange = {
                        mileage =
                            it.filter(Char::isDigit).take(9)
                    },
                    label = {
                        Text("Current mileage (km)")
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )


                // DATABASE ERROR MESSAGE ****************

                if (saveError != null) {

                    Text(
                        text = saveError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }


                // FINISH SETUP **************************

                Button(
                    onClick = {

                        if (vehicleValid && !isSaving) {

                            onComplete(
                                name.trim(),
                                make.trim(),
                                model.trim(),
                                year.toInt(),
                                registration.trim(),
                                mileage.toInt()
                            )
                        }
                    },

                    enabled = vehicleValid && !isSaving,

                    modifier = Modifier.fillMaxWidth()
                ) {

                    if (isSaving) {

                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )

                    } else {

                        Text("Finish Setup")
                    }
                }

                TextButton(
                    onClick = {
                        step = 0
                    },
                    enabled = !isSaving
                ) {
                    Text("Back")
                }
            }
        }
    }
}
