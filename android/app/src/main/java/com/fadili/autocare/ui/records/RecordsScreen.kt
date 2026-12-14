package com.fadili.autocare.ui.records

import android.content.ContentValues
import android.content.Context
import androidx.compose.foundation.horizontalScroll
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
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

private val categories = listOf(
    "All", "Fuel", "Oil", "Tyres", "Coolant", "Engine", "Electrical", "NCT"
)

private data class RecordItem(
    val category: String,
    val title: String,
    val date: String,
    val mileage: String,
    val cost: String,
    val details: String
)

private data class PlanItem(
    val category: String,
    val title: String,
    val dueDate: String,
    val dueMileage: String,
    val notes: String
)

private data class RecordForm(
    val category: String,
    val title: String,
    val date: String,
    val mileage: String,
    val cost: String,
    val notes: String,
    val details: Map<String, String>,
    val checked: Boolean
)

private data class PlanForm(
    val category: String,
    val title: String,
    val dueDate: String,
    val dueMileage: String,
    val notes: String
)

@Composable
fun RecordsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedCategory by remember { mutableStateOf("All") }
    var activeDialog by remember { mutableStateOf<String?>(null) }
    var records by remember { mutableStateOf<List<RecordItem>>(emptyList()) }
    var plans by remember { mutableStateOf<List<PlanItem>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }

    // Reload records when the screen opens or after saving.
    LaunchedEffect(refresh) {
        try {
            val result = withContext(Dispatchers.IO) {
                Pair(loadRecords(context), loadPlans(context))
            }
            records = result.first
            plans = result.second
            error = null
        } catch (e: Exception) {
            error = e.message ?: "Could not load records."
        }
    }

    val filteredRecords = records.filter {
        selectedCategory == "All" || it.category == selectedCategory
    }
    val filteredPlans = plans.filter {
        selectedCategory == "All" || it.category == selectedCategory
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Service Records",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold)
                Text("Manage maintenance, fuel expenses and upcoming services.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category) }
                    )
                }
            }
        }

        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Records Overview", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        SummaryValue(
                            records.size.toString(), "Completed records",
                            Modifier.weight(1f)
                        )
                        SummaryValue(
                            plans.size.toString(), "Maintenance plans",
                            Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (error != null) {
            item {
                Text("Database error: $error",
                    color = MaterialTheme.colorScheme.error)
            }
        }

        item {
            SectionTitle(
                if (selectedCategory == "All") "RECORD HISTORY"
                else "${selectedCategory.uppercase()} RECORDS"
            )
        }

        if (filteredRecords.isEmpty()) {
            item { EmptyCard("No records yet", "Your service history will appear here.") }
        } else {
            items(filteredRecords.size) { index ->
                val record = filteredRecords[index]
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(record.category.uppercase(),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold)
                        Text(record.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold)
                        Text(record.date)
                        if (record.mileage.isNotBlank())
                            Text("Mileage: ${record.mileage} km")
                        Text("Cost: €${record.cost}")
                        if (record.details.isNotBlank())
                            Text(record.details,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item { SectionTitle("PLANNED MAINTENANCE") }

        if (filteredPlans.isEmpty()) {
            item { EmptyCard("No maintenance plans", "Plan a future service to see it here.") }
        } else {
            items(filteredPlans.size) { index ->
                val plan = filteredPlans[index]
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(plan.category.uppercase(),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold)
                        Text(plan.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold)
                        if (plan.dueDate.isNotBlank())
                            Text("Due date: ${plan.dueDate}")
                        if (plan.dueMileage.isNotBlank())
                            Text("Due mileage: ${plan.dueMileage} km")
                        if (plan.notes.isNotBlank()) Text(plan.notes)
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { activeDialog = "record" },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("+ Add Record") }

                OutlinedButton(
                    onClick = { activeDialog = "plan" },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Plan Maintenance") }
            }
        }
    }

    if (activeDialog == "record") {
        AddRecordDialog(
            saving = saving,
            onDismiss = { if (!saving) activeDialog = null },
            onSave = { form ->
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) { saveRecord(context, form) }
                        activeDialog = null
                        refresh++
                    } catch (e: Exception) {
                        error = e.message ?: "Could not save record."
                    } finally {
                        saving = false
                    }
                }
            }
        )
    }

    if (activeDialog == "plan") {
        PlanMaintenanceDialog(
            saving = saving,
            onDismiss = { if (!saving) activeDialog = null },
            onSave = { form ->
                saving = true
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) { savePlan(context, form) }
                        activeDialog = null
                        refresh++
                    } catch (e: Exception) {
                        error = e.message ?: "Could not save plan."
                    } finally {
                        saving = false
                    }
                }
            }
        )
    }
}

// ADD RECORD FORM
@Composable
private fun AddRecordDialog(
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (RecordForm) -> Unit
) {
    var category by remember { mutableStateOf("Fuel") }
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var mileage by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var checked by remember { mutableStateOf(false) }
    val details = remember(category) { mutableStateMapOf<String, String>() }

    val extraFields = when (category) {
        "Fuel" -> listOf("Litres", "Fuel type")
        "Oil" -> listOf("Oil grade", "Oil brand", "Quantity (litres)")
        "Tyres" -> listOf("Service type", "Tyre brand", "Tyre position", "Quantity")
        "Coolant" -> listOf("Coolant type", "Quantity (litres)")
        "Engine" -> listOf("Repair type", "Parts replaced")
        "Electrical" -> listOf("Component", "Work performed")
        "NCT" -> listOf("Test result", "Expiry date")
        else -> emptyList()
    }

    val validDate = parseDate(date) != null
    val validCost = cost.isBlank() || moneyToCents(cost) != null
    val validMileage = mileage.isBlank() ||
        (mileage.toIntOrNull()?.let { it >= 0 } == true)
    val validLitres = category != "Fuel" ||
        (details["Litres"]?.toDoubleOrNull()?.let { it > 0 && it.isFinite() } == true)
    val canSave = title.isNotBlank() && validDate && validCost &&
        validMileage && validLitres &&
        (category != "Fuel" || mileage.isNotBlank())

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Add Record") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CategoryPicker(category, categories.drop(1)) {
                    category = it
                    checked = false
                }
                FormField(title, { title = it }, "Service title")
                FormField(date, { date = it }, "Date (YYYY-MM-DD)")
                FormField(mileage, { mileage = it }, "Odometer (km)",
                    KeyboardType.Number)
                FormField(cost, { cost = it }, "Cost (€)",
                    KeyboardType.Decimal)

                Text("$category Details", fontWeight = FontWeight.Bold)
                extraFields.forEach { field ->
                    FormField(details[field].orEmpty(),
                        { details[field] = it }, field)
                }

                if (category == "Fuel" || category == "Oil") {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(checked, onCheckedChange = { checked = it })
                        Text(if (category == "Fuel") "Full tank"
                             else "Oil filter replaced")
                    }
                }
                FormField(notes, { notes = it }, "Notes (optional)")
                if (!validDate && date.isNotBlank())
                    Text("Enter a valid date.", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave && !saving,
                onClick = {
                    onSave(RecordForm(
                        category, title.trim(), date, mileage, cost,
                        notes.trim(), details.toMap(), checked
                    ))
                }
            ) { Text(if (saving) "Saving..." else "Save") }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// MAINTENANCE PLAN FORM
@Composable
private fun PlanMaintenanceDialog(
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (PlanForm) -> Unit
) {
    var category by remember { mutableStateOf("Oil") }
    var title by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("") }
    var dueMileage by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val validDate = dueDate.isBlank() || parseDate(dueDate) != null
    val validMileage = dueMileage.isBlank() ||
        (dueMileage.toIntOrNull()?.let { it >= 0 } == true)
    val canSave = title.isNotBlank() && validDate && validMileage &&
        (dueDate.isNotBlank() || dueMileage.isNotBlank())

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Plan Maintenance") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CategoryPicker(category, categories.drop(1).filter { it != "Fuel" }) {
                    category = it
                }
                FormField(title, { title = it }, "Service title")
                FormField(dueDate, { dueDate = it }, "Due date (YYYY-MM-DD)")
                FormField(dueMileage, { dueMileage = it }, "Due mileage (km)",
                    KeyboardType.Number)
                Text("Enter a due date, mileage target, or both.",
                    style = MaterialTheme.typography.bodySmall)
                FormField(notes, { notes = it }, "Notes (optional)")
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave && !saving,
                onClick = {
                    onSave(PlanForm(category, title.trim(), dueDate,
                        dueMileage, notes.trim()))
                }
            ) { Text(if (saving) "Saving..." else "Save Plan") }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// SQLITE FUNCTIONS
private fun vehicleId(context: Context): Long {
    val id = context.getSharedPreferences(
        "autocare_setup", Context.MODE_PRIVATE
    ).getLong("vehicle_id", -1L)
    require(id > 0) { "No registered vehicle. Complete onboarding first." }
    return id
}

private fun parseDate(value: String): Long? = try {
    LocalDate.parse(value).atStartOfDay(ZoneId.systemDefault())
        .toInstant().toEpochMilli()
} catch (_: Exception) {
    null
}

private fun displayDate(timestamp: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(timestamp))

private fun moneyToCents(value: String): Long? = try {
    val amount = BigDecimal(value.ifBlank { "0" })
    if (amount.signum() < 0) null
    else amount.multiply(BigDecimal(100))
        .setScale(0, RoundingMode.HALF_UP).longValueExact()
} catch (_: Exception) {
    null
}

private fun displayMoney(cents: Long): String =
    BigDecimal.valueOf(cents, 2).setScale(2).toPlainString()

private fun saveRecord(context: Context, record: RecordForm) {
    val id = vehicleId(context)
    val timestamp = requireNotNull(parseDate(record.date))
    val cost = requireNotNull(moneyToCents(record.cost))
    val helper = DatabaseHelper(context)

    try {
        val values = ContentValues().apply {
            put("vehicleId", id)
            if (record.category == "Fuel") {
                put("filledAt", timestamp)
                put("litres", record.details["Litres"]!!.toDouble())
                put("totalCostCents", cost)
                put("odometerKm", record.mileage.toInt())
                put("fullTank", if (record.checked) 1 else 0)
                put("fuelType", record.details["Fuel type"].orEmpty())
                put("notes", record.notes)
            } else {
                put("category", record.category)
                put("title", record.title)
                put("serviceDate", timestamp)
                if (record.mileage.isNotBlank())
                    put("mileage", record.mileage.toInt())
                put("costCents", cost)
                put("notes", record.notes)

                val json = JSONObject()
                record.details.forEach { (key, value) ->
                    if (value.isNotBlank()) json.put(key, value)
                }
                if (record.category == "Oil")
                    json.put("Filter replaced", record.checked)
                put("detailsJson", json.toString())
            }
        }
        val table = if (record.category == "Fuel")
            "fuel_records" else "maintenance_records"
        helper.writableDatabase.insertOrThrow(table, null, values)
    } finally {
        helper.close()
    }
}

private fun savePlan(context: Context, plan: PlanForm) {
    val helper = DatabaseHelper(context)
    try {
        val values = ContentValues().apply {
            put("vehicleId", vehicleId(context))
            put("category", plan.category)
            put("title", plan.title)
            if (plan.dueDate.isNotBlank())
                put("dueDate", requireNotNull(parseDate(plan.dueDate)))
            if (plan.dueMileage.isNotBlank())
                put("dueMileage", plan.dueMileage.toInt())
            put("status", "UPCOMING")
            put("notes", plan.notes)
        }
        helper.writableDatabase.insertOrThrow("maintenance_plans", null, values)
    } finally {
        helper.close()
    }
}

private fun loadRecords(context: Context): List<RecordItem> {
    val id = vehicleId(context)
    val helper = DatabaseHelper(context)
    val result = mutableListOf<Pair<Long, RecordItem>>()

    try {
        val db = helper.readableDatabase

        db.rawQuery(
            """SELECT category, title, serviceDate, mileage,
                      costCents, notes, detailsJson
               FROM maintenance_records WHERE vehicleId = ?
               ORDER BY serviceDate DESC""",
            arrayOf(id.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val timestamp = cursor.getLong(2)
                val notes = cursor.getString(5).orEmpty()
                val json = cursor.getString(6).orEmpty()
                val detailText = try {
                    val obj = JSONObject(json)
                    obj.keys().asSequence().map { key ->
                        "$key: ${obj.get(key)}"
                    }.joinToString(", ")
                } catch (_: Exception) {
                    ""
                }
                result.add(timestamp to RecordItem(
                    category = cursor.getString(0),
                    title = cursor.getString(1),
                    date = displayDate(timestamp),
                    mileage = if (cursor.isNull(3)) "" else cursor.getInt(3).toString(),
                    cost = displayMoney(cursor.getLong(4)),
                    details = listOf(detailText, notes)
                        .filter { it.isNotBlank() }.joinToString(" | ")
                ))
            }
        }

        db.rawQuery(
            """SELECT filledAt, litres, totalCostCents, odometerKm,
                      fullTank, fuelType, notes
               FROM fuel_records WHERE vehicleId = ?
               ORDER BY filledAt DESC""",
            arrayOf(id.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val timestamp = cursor.getLong(0)
                val details = listOf(
                    "${cursor.getDouble(1)} litres",
                    cursor.getString(5).orEmpty(),
                    if (cursor.getInt(4) == 1) "Full tank" else "",
                    cursor.getString(6).orEmpty()
                ).filter { it.isNotBlank() }.joinToString(" | ")

                result.add(timestamp to RecordItem(
                    "Fuel", "Fuel refill", displayDate(timestamp),
                    cursor.getInt(3).toString(),
                    displayMoney(cursor.getLong(2)), details
                ))
            }
        }

        return result.sortedByDescending { it.first }.map { it.second }
    } finally {
        helper.close()
    }
}

private fun loadPlans(context: Context): List<PlanItem> {
    val helper = DatabaseHelper(context)
    try {
        val result = mutableListOf<PlanItem>()
        helper.readableDatabase.rawQuery(
            """SELECT category, title, dueDate, dueMileage, notes
               FROM maintenance_plans
               WHERE vehicleId = ? AND status = 'UPCOMING'
               ORDER BY dueDate ASC, dueMileage ASC""",
            arrayOf(vehicleId(context).toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(PlanItem(
                    category = cursor.getString(0),
                    title = cursor.getString(1),
                    dueDate = if (cursor.isNull(2)) ""
                        else displayDate(cursor.getLong(2)),
                    dueMileage = if (cursor.isNull(3)) ""
                        else cursor.getInt(3).toString(),
                    notes = cursor.getString(4).orEmpty()
                ))
            }
        }
        return result
    } finally {
        helper.close()
    }
}

// SMALL REUSABLE UI COMPONENTS
@Composable
private fun SectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold)
}

@Composable
private fun SummaryValue(value: String, description: String, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(value, style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold)
        Text(description, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmptyCard(title: String, description: String) {
    ElevatedCard(modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold)
            Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FormField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    keyboard: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = Modifier.fillMaxWidth(),
        singleLine = true
    )
}

@Composable
private fun CategoryPicker(
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth()) {
            Text(selected)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
