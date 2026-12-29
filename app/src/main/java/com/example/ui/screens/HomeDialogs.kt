package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.font.FontWeight
import com.example.data.local.SupplementEntity
import com.example.data.local.WaterLogEntity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.IconButton
import com.example.data.model.MealType
import com.example.data.model.SupplementTiming
import com.example.ui.theme.TrackBratTokens
import com.example.ui.components.StainedGlassDialog
import com.example.ui.components.GlassActionButton

@Composable
fun AddWaterDialog(
    onDismiss: () -> Unit,
    onAdd: (Int, String) -> Unit,
    // v1.3.0: the day's drinks so a mis-tap can be removed individually
    entries: List<WaterLogEntity> = emptyList(),
    onDelete: (Long) -> Unit = {},
    onRemoveLast: () -> Unit = {}
) {
    var customMl by remember { mutableStateOf("250") }
    var drinkLabel by remember { mutableStateOf("Water") }
    val presets = listOf(150, 250, 350, 500, 750, 1000)
    val c = TrackBratTokens.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Water") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { ml ->
                        FilterChip(
                            selected = customMl == ml.toString(),
                            onClick = { customMl = ml.toString() },
                            label = { Text("${ml}ml") },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedContainerColor = TrackBratTokens.colors.ctaBackground,
                                selectedLabelColor = TrackBratTokens.colors.ctaContent
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = customMl,
                    onValueChange = { customMl = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Volume (ml)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = drinkLabel,
                    onValueChange = { drinkLabel = it },
                    label = { Text("Label (Water, Electrolytes, Tea)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // v1.3.0: today's drinks — remove a mis-tapped one, or undo the last
                if (entries.isNotEmpty()) {
                    val total = entries.sumOf { it.amountMl }
                    Text(
                        text = "Logged on this day: $total ml",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    entries.take(8).forEach { e ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "+${e.amountMl} ml",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = c.water,
                                modifier = Modifier.width(86.dp)
                            )
                            Text(
                                text = listOfNotNull(
                                    e.label.takeIf { it.isNotBlank() && it != "Water" && !it.startsWith("supp_") },
                                    java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT)
                                        .format(java.util.Date(e.timestamp))
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDelete(e.id) }, modifier = Modifier.size(36.dp)) {
                                androidx.compose.material3.Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove ${e.amountMl} ml",
                                    tint = c.dangerMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    if (entries.size > 8) {
                        Text(
                            text = "+${entries.size - 8} more",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val last = entries.maxByOrNull { it.timestamp }
                    if (last != null) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                onRemoveLast()
                                onDismiss()
                            },
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(99.dp),
                            modifier = Modifier.fillMaxWidth().testTag("water_undo_last_button")
                        ) {
                            androidx.compose.material3.Icon(
                                Icons.Rounded.Undo,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(6.dp))
                            Text("Undo last drink (−${last.amountMl} ml)")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ml = customMl.toIntOrNull()?.coerceIn(10, 5000) ?: 250
                    onAdd(ml, drinkLabel.ifBlank { "Water" })
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TrackBratTokens.colors.ctaBackground,
                    contentColor = TrackBratTokens.colors.ctaContent
                ),
                modifier = Modifier.testTag("confirm_water_button")
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddProteinShakeDialog(
    defaultProteinG: Float,
    defaultKcal: Float,
    defaultLabel: String,
    onDismiss: () -> Unit,
    onAdd: (scoops: Float, proteinG: Float, kcal: Float, label: String) -> Unit
) {
    var scoops by remember { mutableFloatStateOf(1f) }
    var protein by remember { mutableStateOf(defaultProteinG.toInt().toString()) }
    var kcal by remember { mutableStateOf(defaultKcal.toInt().toString()) }
    var label by remember { mutableStateOf(defaultLabel) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Protein Shake") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0.5f, 1f, 1.5f, 2f).forEach { s ->
                        FilterChip(
                            selected = scoops == s,
                            onClick = {
                                scoops = s
                                protein = (defaultProteinG * s).toInt().toString()
                                kcal = (defaultKcal * s).toInt().toString()
                            },
                            label = { Text("${if (s % 1f == 0f) s.toInt() else s}x") },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedContainerColor = TrackBratTokens.colors.ctaBackground,
                                selectedLabelColor = TrackBratTokens.colors.ctaContent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Shake name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Protein (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = kcal,
                        onValueChange = { kcal = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Calories") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = protein.toFloatOrNull() ?: defaultProteinG
                    val k = kcal.toFloatOrNull() ?: defaultKcal
                    onAdd(scoops, p, k, label.ifBlank { "Whey protein" })
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TrackBratTokens.colors.ctaBackground,
                    contentColor = TrackBratTokens.colors.ctaContent
                ),
                modifier = Modifier.testTag("confirm_shake_button")
            ) { Text("Log Shake") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddSupplementDialog(
    onDismiss: () -> Unit,
    editing: SupplementEntity? = null,
    onAdd: (
        name: String, dose: String, timing: String, stock: Int, trackStock: Boolean, colorHex: Long,
        scheduleType: String, scheduleDays: String, intervalDays: Int,
        iconType: String, waterWithTakeMl: Int, nutrientContentCsv: String
    ) -> Unit
) {
    val palette = listOf(0xFF93AE76L, 0xFFD1926AL, 0xFF6DA8D2L, 0xFFC9A66BL, 0xFFA88C7DL)
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var dose by remember { mutableStateOf(editing?.dose ?: "1 pill") }
    var stock by remember { mutableStateOf((editing?.stockCount ?: 30).toString()) }
    var trackStock by remember { mutableStateOf(editing?.trackStock ?: false) }
    var timing by remember { mutableStateOf(SupplementTiming.fromName(editing?.timing ?: "MORNING")) }
    var selectedColor by remember { mutableLongStateOf(editing?.colorHex ?: palette.first()) }
    // v1.1 schedule
    var scheduleType by remember { mutableStateOf(editing?.scheduleType ?: "DAILY") }
    var selectedDays by remember {
        mutableStateOf(
            (editing?.scheduleDays ?: "").split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
        )
    }
    var intervalText by remember { mutableStateOf((editing?.intervalDays ?: 1).toString()) }
    // v1.1 icon / water / nutrient content
    var iconType by remember { mutableStateOf(editing?.iconType ?: "MEDICINE") }
    var waterText by remember { mutableStateOf(if ((editing?.waterWithTakeMl ?: 0) > 0) editing!!.waterWithTakeMl.toString() else "") }
    var nutrientCsv by remember { mutableStateOf(editing?.nutrientContentCsv ?: "") }

    val dayLabels = listOf("Mon" to 1, "Tue" to 2, "Wed" to 3, "Thu" to 4, "Fri" to 5, "Sat" to 6, "Sun" to 7)

    // v1.2: foggy stained-glass dialog surface with polished edges
    StainedGlassDialog(
        onDismissRequest = onDismiss,
        title = if (editing == null) "New Supplement" else "Edit Supplement"
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.verticalScroll(rememberScrollState())
        ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Supplement name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dose,
                    onValueChange = { dose = it },
                    label = { Text("Dose (optional, e.g. 5g, 1 pill, 1000 IU)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // v1.1: icon type — drink or medicine
                Text("Icon", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SupplementIconType.entries.forEach { t ->
                        FilterChip(
                            selected = iconType == t.name,
                            onClick = { iconType = t.name },
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (t == SupplementIconType.DRINK) {
                                        Text("💧 Drink")
                                    } else {
                                        Text("💊 Medicine")
                                    }
                                }
                            },
                            // v1.2 fix: explicit colors — glass dialog surface can render
                            // default chips white-on-white on older devices
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedContainerColor = TrackBratTokens.colors.ctaBackground,
                                selectedLabelColor = TrackBratTokens.colors.ctaContent
                            )
                        )
                    }
                }

                // v1.1: schedule — daily, specific weekdays, or every N days
                Text("When to show", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("DAILY" to "Every day", "DAYS_OF_WEEK" to "Days of week", "INTERVAL" to "Every N days").forEach { (value, label) ->
                        FilterChip(
                            selected = scheduleType == value,
                            onClick = { scheduleType = value },
                            label = { Text(label) },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedContainerColor = TrackBratTokens.colors.ctaBackground,
                                selectedLabelColor = TrackBratTokens.colors.ctaContent
                            )
                        )
                    }
                }
                if (scheduleType == "DAYS_OF_WEEK") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dayLabels.forEach { (label, dow) ->
                            val active = dow in selectedDays
                            FilterChip(
                                selected = active,
                                onClick = {
                                    selectedDays = if (active) selectedDays - dow else selectedDays + dow
                                },
                                label = { Text(label) },
                                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    selectedContainerColor = TrackBratTokens.colors.ctaBackground,
                                    selectedLabelColor = TrackBratTokens.colors.ctaContent
                                ),
                                modifier = Modifier.fillMaxWidth(1f / 7f)
                            )
                        }
                    }
                }
                if (scheduleType == "INTERVAL") {
                    OutlinedTextField(
                        value = intervalText,
                        onValueChange = { intervalText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Show every N days (e.g. 3 = every 3rd day)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // v1.1: add with water
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Add with water", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Also logs water automatically when taken",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedTextField(
                    value = waterText,
                    onValueChange = { waterText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Water amount (ml, 0 = off)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // v1.1: nutrient content — what this supplement actually contains
                OutlinedTextField(
                    value = nutrientCsv,
                    onValueChange = { nutrientCsv = it },
                    label = { Text("Vitamin & mineral content (per dose)") },
                    supportingText = {
                        Text("e.g. \"vitamin d:25mcg, vitamin c:250mg, b12:100mcg\" — powers your Daily Vitamins card. Empty = not tracked.")
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SupplementTiming.entries.forEach { t ->
                        FilterChip(
                            selected = timing == t,
                            onClick = { timing = t },
                            label = { Text(t.label) },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedContainerColor = TrackBratTokens.colors.ctaBackground,
                                selectedLabelColor = TrackBratTokens.colors.ctaContent
                            )
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Track servings left", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Optional inventory counter",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = trackStock, onCheckedChange = { trackStock = it })
                }
                if (trackStock) {
                    OutlinedTextField(
                        value = stock,
                        onValueChange = { stock = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Servings in bottle") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEach { hex ->
                        val active = selectedColor == hex
                        Surface(
                            shape = CircleShape,
                            color = Color(hex),
                            border = if (active) BorderStroke(2.5.dp, MaterialTheme.colorScheme.onBackground) else null,
                            modifier = Modifier
                                .size(30.dp)
                                .clickable { selectedColor = hex }
                        ) {}
                    }
                }
            }

            // v1.2: glass action buttons instead of flat Material ones
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassActionButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                GlassActionButton(
                    text = if (editing == null) "Add Supplement" else "Save Changes",
                    onClick = {
                        if (name.isNotBlank()) {
                            val daysCsv = selectedDays.sorted().joinToString(",")
                            val interval = intervalText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                            onAdd(
                                name, dose, timing.name, stock.toIntOrNull() ?: 30, trackStock, selectedColor,
                                scheduleType, daysCsv, interval,
                                iconType, waterText.toIntOrNull() ?: 0, nutrientCsv
                            )
                            onDismiss()
                        }
                    },
                    filled = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

enum class SupplementIconType { MEDICINE, DRINK }

@Composable
fun AddMealPrepBatchDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, totalServings: Int, kcalPerServing: Float, protein: Float, carbs: Float, fat: Float) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var servings by remember { mutableStateOf("4") }
    var kcal by remember { mutableStateOf("550") }
    var protein by remember { mutableStateOf("45") }
    var carbs by remember { mutableStateOf("50") }
    var fat by remember { mutableStateOf("16") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Meal Prep Batch") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Batch name (e.g. Chicken & Rice)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = servings,
                        onValueChange = { servings = it.filter(Char::isDigit) },
                        label = { Text("Servings") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = kcal,
                        onValueChange = { kcal = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("kcal / srv") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Protein g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbs,
                        onValueChange = { carbs = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Carbs g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fat,
                        onValueChange = { fat = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Fat g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onAdd(
                            name,
                            servings.toIntOrNull() ?: 4,
                            kcal.toFloatOrNull() ?: 0f,
                            protein.toFloatOrNull() ?: 0f,
                            carbs.toFloatOrNull() ?: 0f,
                            fat.toFloatOrNull() ?: 0f
                        )
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TrackBratTokens.colors.ctaBackground,
                    contentColor = TrackBratTokens.colors.ctaContent
                )
            ) { Text("Save Batch") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SaveMealComboDialog(
    initialMealType: MealType = MealType.LUNCH,
    onDismiss: () -> Unit,
    onSave: (name: String, mealType: MealType) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var mealType by remember { mutableStateOf(initialMealType) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Meal Plan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Bundles everything logged in the selected meal slot into a 1-tap offline meal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Meal name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MealType.entries.forEach { mt ->
                        FilterChip(
                            selected = mealType == mt,
                            onClick = { mealType = mt },
                            label = { Text(mt.displayName) },
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedContainerColor = TrackBratTokens.colors.ctaBackground,
                                selectedLabelColor = TrackBratTokens.colors.ctaContent
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, mealType)
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TrackBratTokens.colors.ctaBackground,
                    contentColor = TrackBratTokens.colors.ctaContent
                )
            ) { Text("Save Meal") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun LogWeightDialog(
    currentWeightKg: Float?,
    useMetric: Boolean,
    onDismiss: () -> Unit,
    onLog: (Float) -> Unit
) {
    // v1.2.1 fix: format with Locale.US so the prefill "80.0" survives the
    // comma-locale parse below — on de/fr/es locales the old "%.1f".format
    // prefilled "80,0" and the Save button then silently did NOTHING.
    val initialDisplay = if (currentWeightKg != null) {
        if (useMetric) "%.1f".format(java.util.Locale.US, currentWeightKg)
        else "%.1f".format(java.util.Locale.US, currentWeightKg * 2.20462f)
    } else ""
    var input by remember { mutableStateOf(initialDisplay) }
    var inputError by remember { mutableStateOf(false) }
    val unit = if (useMetric) "kg" else "lb"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Bodyweight") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }
                        inputError = false
                    },
                    label = { Text("Weight ($unit)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = inputError,
                    supportingText = if (inputError) {
                        { Text("Enter a number greater than 15") }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Saved locally, synced to Health Connect, and automatically updates daily calorie & protein targets if enabled in Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    // v1.2.1: comma-tolerant parse + visible error state (the old
                    // no-op confirm made edits look like they never saved)
                    val v = input.replace(',', '.').toFloatOrNull()
                    if (v != null && v > 15f) {
                        val kg = if (useMetric) v else v / 2.20462f
                        onLog(kg)
                        onDismiss()
                    } else {
                        inputError = true
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TrackBratTokens.colors.ctaBackground,
                    contentColor = TrackBratTokens.colors.ctaContent
                )
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
