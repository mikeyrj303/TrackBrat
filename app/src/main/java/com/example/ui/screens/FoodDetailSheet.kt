package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.FoodItemEntity
import com.example.data.model.MealType
import com.example.data.model.ProteinCategory
import com.example.ui.components.ProteinQualityPill
import com.example.ui.components.proteinCategoryColor
import com.example.ui.theme.TrackBratTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodDetailBottomSheet(
    food: FoodItemEntity,
    initialMealType: MealType,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleOffline: () -> Unit,
    onAdd: (MealType, Float) -> Unit
) {
    val c = TrackBratTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var gramsText by remember(food.id) { mutableStateOf(food.servingSizeG.toInt().toString()) }
    var mealType by remember(food.id, initialMealType) { mutableStateOf(initialMealType) }
    val grams = gramsText.toFloatOrNull()?.coerceIn(1f, 3000f) ?: food.servingSizeG
    val factor = grams / 100f
    val cat = ProteinCategory.fromName(food.proteinCategory)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                com.example.ui.components.FoodStickerImage(
                    imageUrl = food.imageUrl,
                    name = food.name,
                    size = 76.dp,
                    tilt = true,
                    shadow = true
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = food.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = buildString {
                            if (food.brand.isNotBlank()) append(food.brand)
                            if (!food.barcode.isNullOrBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append("#${food.barcode}")
                            }
                        }.ifBlank { "Nutrition item" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onToggleOffline) {
                        Icon(
                            imageVector = if (food.isCachedOffline) Icons.Rounded.OfflinePin else Icons.Rounded.CloudDone,
                            contentDescription = "Save offline",
                            tint = if (food.isCachedOffline) c.emerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("detail_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (food.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (food.isFavorite) c.fat else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Live Macro Summary Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailMacroTile("Calories", "${(food.kcalPer100g * factor).toInt()}", "kcal", c.calories, Modifier.weight(1f))
                DetailMacroTile("Protein", "${"%.1f".format(food.proteinPer100g * factor)}", "g", c.protein, Modifier.weight(1f))
                DetailMacroTile("Carbs", "${"%.1f".format(food.carbsPer100g * factor)}", "g", c.carbs, Modifier.weight(1f))
                DetailMacroTile("Fat", "${"%.1f".format(food.fatPer100g * factor)}", "g", c.fat, Modifier.weight(1f))
            }

            // Protein Quality Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = proteinCategoryColor(cat).copy(alpha = 0.08f),
                border = BorderStroke(1.dp, proteinCategoryColor(cat).copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = proteinCategoryColor(cat),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Protein Quality Profile",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        ProteinQualityPill(score = food.proteinQualityScore, category = cat, compact = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            text = "PDCAAS ${"%.2f".format(food.pdcaas)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "DIAAS ${"%.2f".format(food.diaas)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Leucine ${"%.1f".format(food.leucinePer100g * factor)}g",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.water
                        )
                    }
                    if (food.aminoProfileNote.isNotBlank()) {
                        Text(
                            text = food.aminoProfileNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Serving size controls
            Text("Serving size (grams)", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(food.servingSizeG.toInt(), 30, 50, 100, 150, 200, 250).distinct().forEach { preset ->
                    FilterChip(
                        selected = grams.toInt() == preset,
                        onClick = { gramsText = preset.toString() },
                        label = {
                            Text(if (preset == food.servingSizeG.toInt() && preset != 100) "1 srv (${preset}g)" else "${preset}g")
                        }
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Slider(
                    value = grams.coerceIn(5f, 500f),
                    onValueChange = { gramsText = it.toInt().toString() },
                    valueRange = 5f..500f,
                    colors = SliderDefaults.colors(thumbColor = c.emerald, activeTrackColor = c.emerald),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    suffix = { Text("g") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .width(104.dp)
                        .testTag("detail_grams_input")
                )
            }

            // Meal target chips
            Text("Log to meal", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MealType.entries.forEach { mt ->
                    FilterChip(
                        selected = mealType == mt,
                        onClick = { mealType = mt },
                        label = { Text(mt.displayName) }
                    )
                }
            }

            // Micronutrient strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Fiber ${"%.1f".format(food.fiberPer100g * factor)}g", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Sugar ${"%.1f".format(food.sugarPer100g * factor)}g", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Sodium ${(food.sodiumMgPer100g * factor).toInt()}mg", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Button(
                onClick = { onAdd(mealType, grams) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("detail_add_to_diary_button"),
                shape = RoundedCornerShape(99.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = c.ctaBackground,
                    contentColor = c.ctaContent
                )
            ) {
                Text(
                    text = "Add to ${mealType.displayName} • ${(food.kcalPer100g * factor).toInt()} kcal",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun DetailMacroTile(
    label: String,
    value: String,
    unit: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = tint)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(text = unit, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun CreateCustomFoodDialog(
    onDismiss: () -> Unit,
    onCreate: (
        name: String,
        brand: String,
        barcode: String?,
        servingSizeG: Float,
        kcal: Float,
        protein: Float,
        carbs: Float,
        fat: Float,
        fiber: Float,
        sugar: Float,
        sodiumMg: Float,
        proteinCategory: ProteinCategory,
        isFavorite: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var barcode by remember { mutableStateOf("") }
    var serving by remember { mutableStateOf("100") }
    var kcal by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }
    var fiber by remember { mutableStateOf("0") }
    var category by remember { mutableStateOf(ProteinCategory.COMPLETE_ANIMAL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Offline Food") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Food name*") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Brand") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = serving,
                        onValueChange = { serving = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Serving (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Per 100g values", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kcal,
                        onValueChange = { kcal = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("kcal*") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Protein g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fiber,
                        onValueChange = { fiber = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Fiber g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = barcode,
                        onValueChange = { barcode = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Barcode") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Protein Source Type", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProteinCategory.entries.forEach { pc ->
                        FilterChip(
                            selected = category == pc,
                            onClick = { category = pc },
                            label = { Text(pc.shortLabel) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val k = kcal.toFloatOrNull() ?: 0f
                    onCreate(
                        name, brand, barcode.ifBlank { null },
                        serving.toFloatOrNull() ?: 100f, k,
                        protein.toFloatOrNull() ?: 0f,
                        carbs.toFloatOrNull() ?: 0f,
                        fat.toFloatOrNull() ?: 0f,
                        fiber.toFloatOrNull() ?: 0f,
                        0f, 0f, category, true
                    )
                    onDismiss()
                },
                enabled = name.isNotBlank() && kcal.isNotBlank()
            ) { Text("Save Offline") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
