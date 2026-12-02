package com.fadili.autocare.ui.records

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val recordCategories = listOf(
    "All",
    "Fuel",
    "Oil",
    "Tyres",
    "Coolant",
    "Engine",
    "Electrical",
    "NCT"
)



@Composable
// records function
fun RecordsScreen() {

    var selectedCategory by remember {
        mutableStateOf("All")
    }

    var activeDialog by remember {
        mutableStateOf<String?>(null)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {

        //header
        item {
            Column {
                Text(
                    text = "Service Records",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    text = "Track maintenance, fuel expenses and upcoming services.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // Category filters
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                recordCategories.forEach { category ->

                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = {
                            selectedCategory = category
                        },
                        label = {
                            Text(category)
                        }
                    )
                }
            }
        }

        // Summary
        var recordsNumber=0;
        var plannedMaintenanceNumber=0; //intializing with value 0
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {

                    Text(
                        text ="Records Overview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "$recordsNumber completed records"
                    )

                    Text(
                        text = "$plannedMaintenanceNumber planned maintenance items"
                    )
                }
            }
        }

        // Selected category
        item {
            Text(
                text = if (selectedCategory == "All")
                    "ALL RECORDS"
                else
                    selectedCategory.uppercase(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // Empty records
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    Text(
                        text = "No records yet", //for now !
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = if (selectedCategory == "All")
                            "Your maintenance and fuel history will appear here."
                        else 
                        //no records yet when selecting other category list items
                            "No $selectedCategory records have been added.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Record actions
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Button(
                    onClick = {
                        activeDialog = "Add Record"
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Add Record")
                }

                OutlinedButton(
                    onClick = {
                        activeDialog = "Plan Maintenance"
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Plan Maintenance")
                }
            }
        }
    }

    // Temporary action dialog
    if (activeDialog != null) {
        AlertDialog(
            onDismissRequest = {
                activeDialog = null
            },
            title = {
                Text(activeDialog ?: "")
            },
            text = {
                Text(
                    "Data base not connected yet" // for now !
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        activeDialog = null
                    }
                ) {
                    Text("OK")
                }
            }
        )
    }
}
