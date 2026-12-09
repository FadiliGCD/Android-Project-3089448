
package com.fadili.autocare.ui.records

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material3.*

import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList

import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// RECORD CATEGORIES ******************************************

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

// Temporary UI models.
// We will replace these with Room-backed state later.

private data class RecordItem(
    val category: String,
    val title: String,
    val date: String,
    val mileage: String,
    val cost: String,
    val details: String
)

private data class MaintenancePlanItem(
    val category: String,
    val title: String,
    val dueDate: String,
    val dueMileage: String,
    val notes: String
)

// MAIN RECORDS SCREEN ***************************************

@Composable
fun RecordsScreen() {

    var selectedCategory by remember {
        mutableStateOf("All")
    }

    var activeDialog by remember {
        mutableStateOf<String?>(null)
    }

    val records = remember {
        mutableStateListOf<RecordItem>()
    }

    val plans = remember {
        mutableStateListOf<MaintenancePlanItem>()
    }

    val filteredRecords = records.filter {
        selectedCategory == "All" ||
            it.category == selectedCategory
    }

    val filteredPlans = plans.filter {
        selectedCategory == "All" ||
            it.category == selectedCategory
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
                    text = "Service Records",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Manage maintenance, fuel expenses and upcoming services.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // CATEGORY FILTERS ******************************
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

        // RECORD SUMMARY ********************************
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {

                    Text(
                        text = "Records Overview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {

                        SummaryValue(
                            value = records.size.toString(),
                            description = "Completed records",
                            modifier = Modifier.weight(1f)
                        )

                        SummaryValue(
                            value = plans.size.toString(),
                            description = "Maintenance plans",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // HISTORY HEADER ********************************
        item {
            Text(
                text = if (selectedCategory == "All")
                    "RECORD HISTORY"
                else
                    "${selectedCategory.uppercase()} RECORDS",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // COMPLETED RECORDS ******************************
        if (filteredRecords.isEmpty()) {

            item {
                EmptyRecordsCard(
                    title = "No records yet",
                    description = if (selectedCategory == "All")
                        "Your maintenance and fuel history will appear here."
                    else
                        "No $selectedCategory records have been added."
                )
            }

        } else {

            items(
                count = filteredRecords.size
            ) { index ->

                RecordHistoryCard(
                    record = filteredRecords[index]
                )
            }
        }

        // PLANNED MAINTENANCE ****************************
        item {
            Text(
                text = "PLANNED MAINTENANCE",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (filteredPlans.isEmpty()) {

            item {
                EmptyRecordsCard(
                    title = "No maintenance plans",
                    description = "Plan a future service to see it here."
                )
            }

        } else {

            items(
                count = filteredPlans.size
            ) { index ->

                MaintenancePlanCard(
                    plan = filteredPlans[index]
                )
            }
        }

        // ACTION BUTTONS ********************************
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Button(
                    onClick = {
                        activeDialog = "record"
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("+ Add Record")
                }

                OutlinedButton(
                    onClick = {
                        activeDialog = "plan"
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Plan Maintenance")
                }
            }
        }
    }

    // FORMS **********************************************

    if (activeDialog == "record") {

        AddRecordDialog(
            onDismiss = {
                activeDialog = null
            },
            onSave = { record ->
                records.add(0, record)
                activeDialog = null
            }
        )
    }

    if (activeDialog == "plan") {

        PlanMaintenanceDialog(
            onDismiss = {
                activeDialog = null
            },
            onSave = { plan ->
                plans.add(0, plan)
                activeDialog = null
            }
        )
    }
}

// SUMMARY VALUE *********************************************

@Composable
private fun SummaryValue(
    value: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {

        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// EMPTY RECORD CARD *****************************************

@Composable
private fun EmptyRecordsCard(
    title: String,
    description: String
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {

        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// RECORD HISTORY CARD ***************************************

@Composable
private fun RecordHistoryCard(
    record: RecordItem
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {

        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Text(
                    text = record.category.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = record.date,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Text(
                text = record.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (record.mileage.isNotBlank()) {
                Text("Mileage: ${record.mileage} km")
            }

            if (record.cost.isNotBlank()) {
                Text("Cost: €${record.cost}")
            }

            if (record.details.isNotBlank()) {
                Text(
                    text = record.details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// MAINTENANCE PLAN CARD *************************************

@Composable
private fun MaintenancePlanCard(
    plan: MaintenancePlanItem
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {

        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            Text(
                text = plan.category.uppercase(),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = plan.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (plan.dueDate.isNotBlank()) {
                Text("Due date: ${plan.dueDate}")
            }

            if (plan.dueMileage.isNotBlank()) {
                Text("Due mileage: ${plan.dueMileage} km")
            }

            if (plan.notes.isNotBlank()) {
                Text(
                    text = plan.notes,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

// ADD RECORD FORM *******************************************

@Composable
private fun AddRecordDialog(
    onDismiss: () -> Unit,
    onSave: (RecordItem) -> Unit
) {

    var category by remember {
        mutableStateOf("Fuel")
    }

    var title by remember {
        mutableStateOf("")
    }

    var date by remember {
        mutableStateOf("")
    }

    var mileage by remember {
        mutableStateOf("")
    }

    var cost by remember {
        mutableStateOf("")
    }

    var notes by remember {
        mutableStateOf("")
    }

    var categoryExpanded by remember {
        mutableStateOf(false)
    }

    // Category-specific fields
    val details = remember(category) {
        mutableStateMapOf<String, String>()
    }

    var checkboxValue by remember(category) {
        mutableStateOf(false)
    }

    val extraFields = when (category) {

        "Fuel" -> listOf(
            "Litres",
            "Fuel type"
        )

        "Oil" -> listOf(
            "Oil grade",
            "Oil brand",
            "Quantity (litres)"
        )

        "Tyres" -> listOf(
            "Service type",
            "Tyre brand",
            "Tyre position",
            "Quantity"
        )

        "Coolant" -> listOf(
            "Coolant type",
            "Quantity (litres)"
        )

        "Engine" -> listOf(
            "Repair type",
            "Parts replaced"
        )

        "Electrical" -> listOf(
            "Component",
            "Work performed"
        )

        "NCT" -> listOf(
            "Test result",
            "Expiry date"
        )

        else -> emptyList()
    }

    val validDate = remember(date) {
        try {
            java.time.LocalDate.parse(date)
            true
        } catch (_: Exception) {
            false
        }
    }

    val validCost = cost.isBlank() ||
        (cost.toDoubleOrNull()?.let { it >= 0.0 } == true)

    val validMileage = mileage.isBlank() ||
        (mileage.toIntOrNull()?.let { it >= 0 } == true)

    val validLitres = category != "Fuel" ||
        (details["Litres"]?.toDoubleOrNull()
            ?.let { it > 0.0 } == true)

    val canSave = title.isNotBlank() &&
        validDate &&
        validCost &&
        validMileage &&
        validLitres

    AlertDialog(
        onDismissRequest = onDismiss,

        title = {
            Text("Add Record")
        },

        text = {

            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                // CATEGORY
                Text("Category")

                Box {
                    OutlinedButton(
                        onClick = {
                            categoryExpanded = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(category)
                    }

                    DropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = {
                            categoryExpanded = false
                        }
                    ) {

                        recordCategories.drop(1).forEach {
                            option ->

                            DropdownMenuItem(
                                text = {
                                    Text(option)
                                },
                                onClick = {
                                    category = option
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                // COMMON FIELDS
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Service title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    isError = date.isNotEmpty() && !validDate,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = mileage,
                    onValueChange = { mileage = it },
                    label = { Text("Odometer (km)") },
                    isError = !validMileage,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it },
                    label = { Text("Cost (€)") },
                    isError = !validCost,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // CATEGORY-SPECIFIC FIELDS
                Text(
                    text = "$category Details",
                    fontWeight = FontWeight.Bold
                )

                extraFields.forEach { field ->

                    OutlinedTextField(
                        value = details[field].orEmpty(),
                        onValueChange = {
                            details[field] = it
                        },
                        label = { Text(field) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                if (category == "Fuel" || category == "Oil") {

                    Row(
                        verticalAlignment =
                            androidx.compose.ui.Alignment.CenterVertically
                    ) {

                        Checkbox(
                            checked = checkboxValue,
                            onCheckedChange = {
                                checkboxValue = it
                            }
                        )

                        Text(
                            if (category == "Fuel")
                                "Full tank"
                            else
                                "Oil filter replaced"
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )
            }
        },

        confirmButton = {

            TextButton(
                enabled = canSave,
                onClick = {

                    val categoryDetails = details.entries
                        .filter { it.value.isNotBlank() }
                        .joinToString(", ") {
                            "${it.key}: ${it.value}"
                        }

                    val checkboxDetails = when (category) {
                        "Fuel" -> "Full tank: $checkboxValue"
                        "Oil" -> "Filter replaced: $checkboxValue"
                        else -> ""
                    }

                    val allDetails = listOf(
                        categoryDetails,
                        checkboxDetails,
                        notes
                    ).filter { it.isNotBlank() }
                        .joinToString(" | ")

                    onSave(
                        RecordItem(
                            category = category,
                            title = title.trim(),
                            date = date,
                            mileage = mileage,
                            cost = cost,
                            details = allDetails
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

// PLAN MAINTENANCE FORM *************************************

@Composable
private fun PlanMaintenanceDialog(
    onDismiss: () -> Unit,
    onSave: (MaintenancePlanItem) -> Unit
) {

    var category by remember {
        mutableStateOf("Oil")
    }

    var title by remember {
        mutableStateOf("")
    }

    var dueDate by remember {
        mutableStateOf("")
    }

    var dueMileage by remember {
        mutableStateOf("")
    }

    var notes by remember {
        mutableStateOf("")
    }

    var expanded by remember {
        mutableStateOf(false)
    }

    val validDate = dueDate.isBlank() || try {
        java.time.LocalDate.parse(dueDate)
        true
    } catch (_: Exception) {
        false
    }

    val validMileage = dueMileage.isBlank() ||
        (dueMileage.toIntOrNull()?.let { it >= 0 } == true)

    val canSave = title.isNotBlank() &&
        (dueDate.isNotBlank() || dueMileage.isNotBlank()) &&
        validDate &&
        validMileage

    AlertDialog(
        onDismissRequest = onDismiss,

        title = {
            Text("Plan Maintenance")
        },

        text = {

            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Text("Category")

                Box {
                    OutlinedButton(
                        onClick = {
                            expanded = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(category)
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = {
                            expanded = false
                        }
                    ) {

                        recordCategories
                            .drop(1)
                            .filter { it != "Fuel" }
                            .forEach { option ->

                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        category = option
                                        expanded = false
                                    }
                                )
                            }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Service title") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Due date (YYYY-MM-DD)") },
                    isError = !validDate,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = dueMileage,
                    onValueChange = { dueMileage = it },
                    label = { Text("Due mileage (km)") },
                    isError = !validMileage,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Enter a due date, a mileage target, or both.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },

        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {

                    onSave(
                        MaintenancePlanItem(
                            category = category,
                            title = title.trim(),
                            dueDate = dueDate,
                            dueMileage = dueMileage,
                            notes = notes
                        )
                    )
                }
            ) {
                Text("Save Plan")
            }
        },

        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
