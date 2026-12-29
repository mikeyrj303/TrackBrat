package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DiaryEntryEntity
import com.example.data.model.MealType
import com.example.data.model.ProteinCategory
import com.example.ui.DailyNutritionUiState
import com.example.ui.components.ProteinQualityPill
import com.example.ui.theme.TrackBratTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun DiaryScreen(
    state: DailyNutritionUiState,
    onSelectDate: (LocalDate) -> Unit,
    onAddFoodToMeal: (MealType) -> Unit,
    onOpenScanner: (MealType) -> Unit,
    onUpdateEntryGrams: (DiaryEntryEntity, Float) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onSaveMealCombo: (MealType) -> Unit,
    modifier: Modifier = Modifier,
    // v1.3.0: hoisted so tapping the Diary tab again scrolls back to the top
    listState: LazyListState = rememberLazyListState()
) {
    val c = TrackBratTokens.colors
    var editingEntry by remember { mutableStateOf<DiaryEntryEntity?>(null) }
    // v1.3.0: full year / month / day picker in the app theme
    var showDatePicker by remember { mutableStateOf(false) }
    val zone = remember { java.time.ZoneId.systemDefault() }

    // 7-day interactive strip centered around today / selected date
    val weekDays = remember(state.selectedDate) {
        val anchor = state.selectedDate
        (-3..3).map { anchor.plusDays(it.toLong()) }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Food Diary",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = state.selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = c.emeraldContainer,
                    border = BorderStroke(1.dp, c.emerald.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("diary_scan_button")
                        .clickable { onOpenScanner(MealType.LUNCH) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = "Scan barcode",
                            tint = c.emerald
                        )
                    }
                }
            }
        }

        // v1.3.0: date bar — tap to pick any year / month / day, plus a "Today" shortcut
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, c.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .testTag("diary_date_picker_button")
                        .clickable { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = c.emerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = state.selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "Choose date",
                            tint = c.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (state.selectedDate != LocalDate.now()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = c.ctaBackground,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .testTag("diary_today_button")
                            .clickable { onSelectDate(LocalDate.now()) }
                    ) {
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = c.ctaContent,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }

        // Week day selector strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                weekDays.forEach { day ->
                    val selected = day == state.selectedDate
                    val isToday = day == LocalDate.now()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) c.ctaBackground else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            when {
                                selected -> c.ctaBackground
                                isToday -> c.protein.copy(alpha = 0.55f)
                                else -> c.cardBorder
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectDate(day) }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = day.format(DateTimeFormatter.ofPattern("EEE")).take(2),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) c.ctaContent.copy(alpha = 0.72f)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = day.dayOfMonth.toString(),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) c.ctaContent
                                else MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }

        // Summary equation banner — v1.1: net math now adds up:
        // Left = Goal + Burn − Eaten (matches Today screen hero & remainingKcal)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, c.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DiarySummaryCell("Goal", "${state.goals.dailyKcalGoal}", c.textMuted)
                        Text("+", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        DiarySummaryCell("Burn", "${state.burnedKcal.toInt()}", c.calories)
                        Text("−", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        DiarySummaryCell("Eaten", "${state.totalKcal.toInt()}", c.emerald)
                        Text("=", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        DiarySummaryCell(
                            "Left",
                            "${state.remainingKcal}",
                            if (state.remainingKcal >= 0) c.water else c.calories
                        )
                    }
                    HorizontalDivider(color = c.cardBorderSubtle, thickness = 0.5.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Protein ${state.totalProteinG.toInt()}g / ${state.goals.proteinGoalG}g",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.protein
                        )
                        if (!state.goals.includeWorkoutBurnInBudget) {
                            Text(
                                text = "burn shown for info only",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Meal sections
        MealType.entries.forEach { mealType ->
            item(key = "meal_section_${mealType.name}") {
                val entries = state.diaryEntries.filter { it.mealType == mealType.name }
                MealDiarySection(
                    mealType = mealType,
                    entries = entries,
                    onAddClick = { onAddFoodToMeal(mealType) },
                    onSaveMealClick = { onSaveMealCombo(mealType) },
                    onEditEntry = { editingEntry = it },
                    onDeleteEntry = { onDeleteEntry(it.id) }
                )
            }
        }
    }

    editingEntry?.let { entry ->
        EditEntryGramsDialog(
            entry = entry,
            onDismiss = { editingEntry = null },
            onConfirm = { newGrams ->
                onUpdateEntryGrams(entry, newGrams)
                editingEntry = null
            }
        )
    }

    // v1.3.0: Material 3 date picker — the system-style year / month / day chooser,
    // re-coloured with the app palette so it matches the frosted-glass theme
    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.selectedDate
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(
                    onClick = {
                        pickerState.selectedDateMillis?.let { ms ->
                            val picked = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneOffset.UTC).toLocalDate()
                            onSelectDate(picked)
                        }
                        showDatePicker = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.ctaBackground,
                        contentColor = c.ctaContent
                    ),
                    shape = RoundedCornerShape(99.dp)
                ) { Text("Show day") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            },
            colors = DatePickerDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                headlineContentColor = MaterialTheme.colorScheme.onBackground,
                weekdayContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                subheadContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                navigationContentColor = MaterialTheme.colorScheme.onSurface,
                yearContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledYearContentColor = c.textMuted.copy(alpha = 0.5f),
                currentYearContentColor = c.emerald,
                selectedYearContentColor = c.ctaContent,
                disabledDayContentColor = c.textMuted.copy(alpha = 0.5f),
                selectedDayContentColor = c.ctaContent,
                disabledSelectedDayContentColor = c.ctaContent.copy(alpha = 0.5f),
                dayContentColor = MaterialTheme.colorScheme.onSurface,
                todayContentColor = c.emerald,
                todayDateBorderColor = c.emerald.copy(alpha = 0.6f),
                dayInSelectionRangeContainerColor = c.emeraldContainer,
                dayInSelectionRangeContentColor = MaterialTheme.colorScheme.onSurface,
                selectedDayContainerColor = c.ctaBackground,
                disabledSelectedDayContainerColor = c.cardElevated
            )
        ) {
            DatePicker(state = pickerState, showModeToggle = true)
        }
    }
}

@Composable
private fun DiarySummaryCell(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MealDiarySection(
    mealType: MealType,
    entries: List<DiaryEntryEntity>,
    onAddClick: () -> Unit,
    onSaveMealClick: () -> Unit,
    onEditEntry: (DiaryEntryEntity) -> Unit,
    onDeleteEntry: (DiaryEntryEntity) -> Unit
) {
    val c = TrackBratTokens.colors
    val icon = when (mealType) {
        MealType.BREAKFAST -> Icons.Rounded.LocalCafe
        MealType.LUNCH -> Icons.Rounded.LunchDining
        MealType.DINNER -> Icons.Rounded.NightsStay
        MealType.SNACK -> Icons.Rounded.Restaurant
    }
    val totalKcal = entries.sumOf { it.kcal.toDouble() }.toInt()
    val totalP = entries.sumOf { it.proteinG.toDouble() }.toInt()

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = mealType.displayName,
                                tint = c.emerald,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = mealType.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (entries.isEmpty()) "No items yet"
                            else "$totalKcal kcal • ${totalP}g protein",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (entries.isNotEmpty()) {
                        IconButton(
                            onClick = onSaveMealClick,
                            modifier = Modifier.testTag("save_combo_${mealType.name}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = "Save ${mealType.displayName} as favorite meal",
                                tint = c.carbs,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onAddClick,
                        modifier = Modifier.testTag("add_food_${mealType.name}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add food to ${mealType.displayName}",
                            tint = c.emerald
                        )
                    }
                }
            }

            entries.forEach { entry ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.example.ui.components.FoodStickerImage(
                            imageUrl = entry.imageUrl,
                            name = entry.foodName,
                            size = 42.dp,
                            tilt = true,
                            shadow = true
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = entry.foodName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (entry.syncedToHealthConnect) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = "Synced to Health Connect",
                                        tint = c.emerald,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${entry.grams.toInt()}g • ${entry.kcal.toInt()} kcal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "P ${"%.0f".format(entry.proteinG)}g",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.protein
                                )
                                ProteinQualityPill(
                                    score = entry.proteinQualityScore,
                                    category = ProteinCategory.fromName(entry.proteinCategory),
                                    compact = true
                                )
                            }
                        }
                        IconButton(onClick = { onEditEntry(entry) }) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit grams",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { onDeleteEntry(entry) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete entry",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditEntryGramsDialog(
    entry: DiaryEntryEntity,
    onDismiss: () -> Unit,
    onConfirm: (Float) -> Unit
) {
    var gramsText by remember { mutableStateOf(entry.grams.toInt().toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adjust Serving") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(entry.foodName, style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    gramsText.toFloatOrNull()?.takeIf { it > 0f }?.let(onConfirm)
                }
            ) { Text("Update") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
