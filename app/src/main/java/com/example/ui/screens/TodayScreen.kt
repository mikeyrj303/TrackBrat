package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.health.HealthConnectStatus
import com.example.data.local.FoodItemEntity
import com.example.data.local.MealPrepBatchEntity
import com.example.data.local.SavedMealEntity
import com.example.data.local.SupplementEntity
import com.example.data.local.WeightLogEntity
import com.example.data.model.MealType
import com.example.data.model.ProteinCategory
import com.example.data.model.SupplementTiming
import com.example.ui.DailyNutritionUiState
import com.example.ui.DaySummary
import com.example.ui.ProteinProfileSummary
import com.example.ui.components.DailyVitaminsCard
import com.example.ui.components.DetailRingDial
import com.example.ui.components.GymManeAreaChart
import com.example.ui.components.MealPrepBowlIcon
import com.example.ui.components.ProteinQualityRadarCard
import com.example.ui.components.ProteinShakerGraphic
import com.example.ui.components.RecessedPlateDial
import com.example.ui.components.SupplementTubIcon
import com.example.ui.components.WaterBottleGraphic
import com.example.ui.components.proteinCategoryColor
import com.example.ui.theme.TrackBratTokens
import com.example.ui.components.QuickSearchBarRow
import com.example.ui.components.TotalNutritionProfileCard
import com.example.ui.components.WeekProgressDayStrip
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Exact GymMane-inspired matte dark Nutrition Home screen with top Total Nutrition Profile,
 * 7-day ring strip, quick search bar, flat 3D recessed meal plate (no filling ring),
 * logged food rows, realistic 3D water & protein bottles, supplements, meal prep/plans,
 * in-detail dials, protein quality DNA card, and area trend charts.
 * Every section can be individually toggled in Settings.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TodayScreen(
    state: DailyNutritionUiState,
    favoriteFoods: List<FoodItemEntity>,
    savedMeals: List<SavedMealEntity>,
    mealPrepBatches: List<MealPrepBatchEntity>,
    weekSummaries: List<DaySummary>,
    weightLogs: List<WeightLogEntity>,
    hcStatus: HealthConnectStatus,
    onSelectDate: (LocalDate) -> Unit,
    onOpenFavoritesTab: () -> Unit,
    onOpenSavedMealsTab: () -> Unit,
    onOpenDiaryTab: () -> Unit,
    onOpenSearch: (MealType) -> Unit,
    onOpenCreateCustomFood: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenTrendsTab: () -> Unit,
    onOpenSettings: () -> Unit,
    onQuickAddWater: (Int) -> Unit,
    onOpenWaterDialog: () -> Unit,
    onQuickAddShake: () -> Unit,
    onOpenShakeDialog: () -> Unit,
    onToggleSupplement: (SupplementEntity) -> Unit,
    onOpenAddSupplement: () -> Unit,
    onRestockSupplement: (SupplementEntity) -> Unit,
    onEditSupplement: (SupplementEntity) -> Unit,
    onDeleteSupplement: (SupplementEntity) -> Unit,
    onOpenAddMealPrep: () -> Unit,
    onLogMealPrepServing: (MealPrepBatchEntity, MealType) -> Unit,
    onDeleteMealPrep: (Long) -> Unit,
    onLogSavedMeal: (SavedMealEntity) -> Unit,
    onOpenSaveMealDialog: (MealType) -> Unit,
    onSyncHealthConnect: () -> Unit,
    onOpenWeightDialog: () -> Unit,
    // v1.3.0
    onUndoWater: () -> Unit = {},
    onDeleteWater: (Long) -> Unit = {},
    onOpenHistory: (HistoryMetric) -> Unit = {},
    onDeleteSavedMeal: (SavedMealEntity) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val c = TrackBratTokens.colors
    // v1.2 fix: keep the chosen meal category across dialog/refresh/recomposition
    // (was plain remember — reset to LUNCH after adding food to another category)
    var activeMeal by rememberSaveable { mutableStateOf(MealType.LUNCH) }
    var sortSupplementsByTime by remember { mutableStateOf(false) }
    var waterMenuOpen by remember { mutableStateOf(false) }
    var deletingMeal by remember { mutableStateOf<SavedMealEntity?>(null) }
    val haptic = LocalHapticFeedback.current

    val mealEntries = state.diaryEntries.filter { it.mealType == activeMeal.name }
    val mealKcal = mealEntries.sumOf { it.kcal.toDouble() }.toFloat()
    val mealProtein = mealEntries.sumOf { it.proteinG.toDouble() }.toFloat()
    val mealCarbs = mealEntries.sumOf { it.carbsG.toDouble() }.toFloat()
    val mealFat = mealEntries.sumOf { it.fatG.toDouble() }.toFloat()

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header matching GymMane's exact Nutrition summary visual
        item {
            val formattedDate = remember(state.selectedDate) {
                state.selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d"))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Nutrition",
                        style = MaterialTheme.typography.headlineSmallIfAvailable().copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textMuted
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, c.cardBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .testTag("home_hc_pill")
                            .clickable(onClick = onSyncHealthConnect)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "Sync Google Health Connect",
                                tint = if (hcStatus.isConnected) c.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, c.cardBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .testTag("home_settings_button")
                            .clickable(onClick = onOpenSettings)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings and Display Toggles",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        // 7-day circular ring progress strip
        if (state.goals.showWeekDayStrip) {
            item {
                WeekProgressDayStrip(
                    selectedDate = state.selectedDate,
                    weekSummaries = weekSummaries,
                    dailyKcalGoal = state.goals.dailyKcalGoal,
                    onSelectDate = onSelectDate
                )
            }
        }

        // Top Total Nutrition Profile Hero Card (exact GymMane visual!)
        if (state.goals.showTopNutritionSummary) {
            item {
                TotalNutritionProfileCard(
                    eatenKcal = state.totalKcal.toInt(),
                    burnedKcal = state.burnedKcal.toInt(),
                    effectiveGoalKcal = state.effectiveKcalGoal,
                    remainingKcal = state.remainingKcal,
                    carbsG = state.totalCarbsG,
                    carbsGoalG = state.goals.carbsGoalG,
                    proteinG = state.totalProteinG,
                    proteinGoalG = state.goals.proteinGoalG,
                    fatG = state.totalFatG,
                    fatGoalG = state.goals.fatGoalG
                )
            }
        }

        // "What did you eat?" quick search bar + circular + custom food button
        if (state.goals.showQuickSearchBar) {
            item {
                QuickSearchBarRow(
                    onSearchClick = { onOpenSearch(activeMeal) },
                    onAddClick = onOpenCreateCustomFood
                )
            }
        }

        // Top Two-Up Cards: Favourites | Saved meals (exact GymMane layout!)
        if (state.goals.showQuickCollections) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickCollectionCard(
                        title = "Favourites",
                        subtitle = if (favoriteFoods.isEmpty()) "Tap ☆ on a food" else "${favoriteFoods.size} starred foods",
                        watermarkIcon = Icons.Rounded.StarOutline,
                        onClick = onOpenFavoritesTab,
                        modifier = Modifier.weight(1f)
                    )
                    QuickCollectionCard(
                        title = "Saved meals",
                        subtitle = if (savedMeals.isEmpty()) "Create my dish" else "${savedMeals.size} saved dishes",
                        watermarkIcon = Icons.Rounded.Restaurant,
                        onClick = onOpenSavedMealsTab,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Clean Typography Meal Tab Row with active copper dots: Breakfast •  Lunch  Dinner •  Snacks
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MealType.entries.forEach { mt ->
                    val selected = activeMeal == mt
                    val hasEntries = state.diaryEntries.any { it.mealType == mt.name }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .testTag("meal_tab_${mt.name}")
                            .clickable { activeMeal = mt }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = mt.displayName,
                                style = if (selected) {
                                    MaterialTheme.typography.headlineSmallIfAvailable().copy(fontWeight = FontWeight.Bold)
                                } else {
                                    MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal)
                                },
                                color = if (selected) MaterialTheme.colorScheme.onBackground else c.textMuted
                            )
                            if (hasEntries && !selected) {
                                Spacer(modifier = Modifier.width(3.dp))
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(c.protein)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active Meal Hero Card (Exact GymMane Card!)
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, c.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onOpenSearch(activeMeal) },
                            contentAlignment = Alignment.Center
                        ) {
                            RecessedPlateDial(
                                progress = if (state.effectiveKcalGoal > 0) mealKcal / (state.effectiveKcalGoal * 0.35f) else 0f,
                                accentColor = c.protein,
                                isEmpty = mealEntries.isEmpty(),
                                centerValue = "",
                                modifier = Modifier.size(110.dp)
                            )
                            if (mealEntries.isNotEmpty()) {
                                com.example.ui.components.FoodPlateCluster(
                                    items = mealEntries.map { it.imageUrl to it.foodName },
                                    size = 104.dp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "${mealKcal.toInt()}",
                                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "kcal",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }
                            Text(
                                text = when {
                                    mealEntries.isEmpty() -> "Nothing logged yet."
                                    state.burnedKcal > 0f -> "${mealEntries.size} item(s) • ${state.remainingKcal} left today (+${state.burnedKcal.toInt()} burn)"
                                    else -> "${mealEntries.size} item(s) • ${state.remainingKcal} kcal left today"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MacroMiniPill("P", "${mealProtein.toInt()}g", c.protein)
                                MacroMiniPill("C", "${mealCarbs.toInt()}g", c.carbs)
                                MacroMiniPill("F", "${mealFat.toInt()}g", c.fat)
                            }
                        }

                        // Circular "..." button matching screenshot
                        Surface(
                            shape = CircleShape,
                            color = c.cardElevated,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { onOpenSaveMealDialog(activeMeal) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "Save meal options",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Logged food rows right inside the active meal card (exact GymMane visual!)
                    if (mealEntries.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            mealEntries.forEach { entry ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = c.cardElevated,
                                    border = BorderStroke(1.dp, c.cardBorderSubtle),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable(onClick = onOpenDiaryTab)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        com.example.ui.components.FoodStickerImage(
                                            imageUrl = entry.imageUrl,
                                            name = entry.foodName,
                                            size = 44.dp,
                                            tilt = true,
                                            shadow = true
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = entry.foodName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onBackground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${entry.grams.toInt()} g",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = c.textMuted
                                                )
                                                Text("P ${entry.proteinG.toInt()}", style = MaterialTheme.typography.labelSmall, color = c.protein)
                                                Text("C ${entry.carbsG.toInt()}", style = MaterialTheme.typography.labelSmall, color = c.carbs)
                                                Text("F ${entry.fatG.toInt()}", style = MaterialTheme.typography.labelSmall, color = c.emerald)
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "${entry.kcal.toInt()} kcal",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom White Pill Button + Circular Lightning / Barcode Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onOpenSearch(activeMeal) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.ctaBackground,
                                contentColor = c.ctaContent
                            ),
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("home_add_meal_button")
                        ) {
                            Text(
                                text = "Add to ${activeMeal.displayName.lowercase()}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }

                        // Barcode scanner lightning action button
                        Surface(
                            shape = CircleShape,
                            color = c.cardElevated,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .testTag("home_scan_barcode_button")
                                .clickable(onClick = onOpenScanner)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCodeScanner,
                                    contentDescription = "Quick scan barcode",
                                    tint = c.carbs,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Side-by-Side Realistic Water Bottle & Protein Shaker Cards (toggleable individually!)
        if (state.goals.showWaterCard || state.goals.showProteinCard) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.goals.showWaterCard) {
                        // WATER Bottle Card — v1.2.1: blue haze glow behind + frosted-glass
                        // panel (translucent tint + top specular edge, no runtime blur)
                        com.example.ui.components.AmbientGlow(glowColor = c.water, modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .testTag("water_wave_tile")
                                // v1.3.0: tap still quick-adds; holding the glass opens the
                                // undo / custom-amount popup so a mis-tap can be reversed
                                .combinedClickable(
                                    onClick = { onQuickAddWater(250) },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        waterMenuOpen = true
                                    }
                                )
                        ) {
                    // v1.2.1: frosted-glass layers + content stacked in one Box
                    Box(modifier = Modifier.fillMaxWidth()) {
                        com.example.ui.components.FrostedPanelOverlay(
                            accent = c.water,
                            modifier = Modifier.matchParentSize()
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "WATER",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = CircleShape,
                                color = c.cardElevated,
                                border = BorderStroke(1.dp, c.cardBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .testTag("water_more_button")
                                    .clickable(onClick = onOpenWaterDialog)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreHoriz,
                                        contentDescription = "Custom water amount",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            WaterBottleGraphic(
                                progress = state.totalWaterMl.toFloat() / state.goals.waterGoalMl.coerceAtLeast(1),
                                liquidTopColor = c.water,
                                liquidBottomColor = c.waterDeep,
                                modifier = Modifier.height(198.dp)
                            )
                        }

                        Row(verticalAlignment = Alignment.Bottom) {
                            val litText = if (state.totalWaterMl % 1000 == 0) {
                                "${state.totalWaterMl / 1000}"
                            } else {
                                "%.2f".format(state.totalWaterMl / 1000f).trimEnd('0').trimEnd('.')
                            }
                            Text(
                                text = litText,
                                style = MaterialTheme.typography.displaySmallCompat().copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "/ ${"%.1f".format(state.goals.waterGoalMl / 1000f).removeSuffix(".0")} L",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textMuted,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Tap: + 250 ml • Hold: undo / log amount",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.water,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } // content Column
                    } // frosted Box
                        } // Surface content
                        // v1.3.0: long-press glass popup — undo the last drink or log another amount
                        if (waterMenuOpen) {
                            val lastDrink = state.waterLogs.maxByOrNull { it.timestamp }
                            androidx.compose.ui.window.Popup(
                                alignment = Alignment.Center,
                                onDismissRequest = { waterMenuOpen = false },
                                properties = androidx.compose.ui.window.PopupProperties(
                                    focusable = true,
                                    dismissOnClickOutside = true
                                )
                            ) {
                                com.example.ui.components.GlassPopupCard(
                                    title = if (lastDrink != null) "Last drink: +${lastDrink.amountMl} ml" else "No drinks yet today",
                                    accentColor = c.water,
                                    editLabel = if (lastDrink != null) "Undo last drink (−${lastDrink.amountMl} ml)" else "Log a drink",
                                    deleteLabel = "Open water log (edit & remove)",
                                    onEdit = {
                                        waterMenuOpen = false
                                        if (lastDrink != null) onUndoWater() else onOpenWaterDialog()
                                    },
                                    onDelete = {
                                        waterMenuOpen = false
                                        onOpenWaterDialog()
                                    }
                                )
                            }
                        }
                        } // AmbientGlow water
                    } // showWaterCard

                    if (state.goals.showProteinCard) {
                        // PROTEIN Shaker Card — v1.2.1: glow tinted to the protein drink
                        // colour (follows the theme: copper, blossom pink, neon orange…)
                        // + matching frosted-glass panel.
                        com.example.ui.components.AmbientGlow(glowColor = c.protein, modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .testTag("shake_wave_tile")
                                .clickable { onQuickAddShake() }
                        ) {
                    // v1.2.1: frosted-glass layers + content stacked in one Box
                    Box(modifier = Modifier.fillMaxWidth()) {
                        com.example.ui.components.FrostedPanelOverlay(
                            accent = c.protein,
                            modifier = Modifier.matchParentSize()
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "PROTEIN",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = CircleShape,
                                color = c.cardElevated,
                                border = BorderStroke(1.dp, c.cardBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .testTag("shake_more_button")
                                    .clickable(onClick = onOpenShakeDialog)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreHoriz,
                                        contentDescription = "Custom shake amount",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ProteinShakerGraphic(
                                progress = state.totalProteinG / state.goals.proteinGoalG.coerceAtLeast(1),
                                liquidTopColor = c.protein,
                                liquidBottomColor = c.proteinDeep,
                                modifier = Modifier.height(198.dp)
                            )
                        }

                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${state.totalProteinG.toInt()}",
                                style = MaterialTheme.typography.displaySmallCompat().copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "/ ${state.goals.proteinGoalG} g",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textMuted,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Tap: + ${state.goals.defaultShakeLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.protein,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } // content Column
                    } // frosted Box
                        } // Surface content
                        } // AmbientGlow protein
                    } // showProteinCard
                } // cards Row
            } // item
        } // showWaterCard||showProteinCard if

        // SUPPLEMENTS Card (Exact GymMane style + optional stock counter!)
        if (state.goals.showSupplementsCard) {
            item {
                val orderedSupps = remember(state.supplements, sortSupplementsByTime) {
                    if (sortSupplementsByTime) state.supplements.sortedBy { SupplementTiming.fromName(it.timing).ordinal }
                    else state.supplements
                }
                SupplementsSectionCard(
                    supplements = orderedSupps,
                    takenIds = state.takenSupplementIds,
                    globalShowStock = state.goals.showSupplementStockCounter,
                    onToggle = onToggleSupplement,
                    onAdd = onOpenAddSupplement,
                    onRestock = onRestockSupplement,
                    onToggleSort = { sortSupplementsByTime = !sortSupplementsByTime },
                    onEdit = onEditSupplement,
                    onDelete = onDeleteSupplement
                )
            }
        }

        // MEAL PREP Card (+ New batch)
        if (state.goals.showMealPrepCard) {
            item {
                MealPrepSectionCard(
                    batches = mealPrepBatches,
                    onNewBatch = onOpenAddMealPrep,
                    onLogServing = { batch -> onLogMealPrepServing(batch, activeMeal) },
                    onDeleteBatch = onDeleteMealPrep
                )
            }
        }

        // MEAL PLANS Card (+ New plan) — v1.3.0: plans can be deleted right from the card
        if (state.goals.showMealPlansCard) {
            item {
                MealPlansSectionCard(
                    savedMeals = savedMeals,
                    onNewPlan = { onOpenSaveMealDialog(activeMeal) },
                    onLogMeal = onLogSavedMeal,
                    onDeleteMeal = { deletingMeal = it }
                )
            }
        }

        // IN DETAIL (Sugar & Sodium dials matching screenshot!)
        if (state.goals.showInDetailCards) {
            item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "IN DETAIL",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                    color = c.textMuted,
                    modifier = Modifier.padding(start = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InDetailRingCard(
                        title = "SUGAR",
                        valueText = "${state.totalSugarG.toInt()}",
                        unit = "g",
                        goalText = "/ ${state.goals.sugarGoalG} g",
                        progress = state.totalSugarG / state.goals.sugarGoalG.coerceAtLeast(1),
                        accent = c.carbs,
                        icon = Icons.Rounded.Inventory2,
                        modifier = Modifier.weight(1f)
                    )
                    val sodiumGrams = state.totalSodiumMg / 1000f
                    val sodiumGoalG = state.goals.sodiumGoalMg / 1000f
                    InDetailRingCard(
                        title = "SODIUM",
                        valueText = if (sodiumGrams < 0.05f) "0" else "%.1f".format(sodiumGrams),
                        unit = "g",
                        goalText = "/ ${"%.1f".format(sodiumGoalG)} g",
                        progress = sodiumGrams / sodiumGoalG.coerceAtLeast(0.1f),
                        accent = c.weightBlue,
                        icon = Icons.Rounded.Grain,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            }
        }

        // PROTEIN QUALITY Card (Exact GymMane 9-axis Essential Amino Acid Radar!)
        if (state.goals.showProteinQualityCard) {
            item {
                ProteinQualityRadarCard(profile = state.proteinProfile)
            }
        }

        // PERSONALIZED DAILY VITAMINS & MINERALS Card (toggleable in Settings!)
        if (state.goals.showVitaminsCard) {
            item {
                DailyVitaminsCard(summary = state.vitaminsSummary)
            }
        }

        // THIS WEEK Area Chart Card (Exact GymMane chart!)
        if (state.goals.showTrendCharts) {
            item {
            val activeDays = weekSummaries.filter { it.kcal > 0f }
            val avgKcal = if (activeDays.isNotEmpty()) activeDays.map { it.kcal }.average().toInt() else 0
            val avgProt = if (activeDays.isNotEmpty()) activeDays.map { it.proteinG }.average().toInt() else 0
            val onTarget = activeDays.count {
                it.kcal >= state.goals.dailyKcalGoal * 0.85f && it.kcal <= state.goals.dailyKcalGoal * 1.1f
            }
            val labels = weekSummaries.map { iso ->
                runCatching {
                    LocalDate.parse(iso.dateIso).dayOfWeek.name.first().toString()
                }.getOrDefault(" ")
            }

            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, c.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .clickable(onClick = onOpenTrendsTab)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.ShowChart,
                                contentDescription = null,
                                tint = c.protein,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "THIS WEEK",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        // v1.3.0: single-icon button that opens the fullscreen history
                        // (range shortcuts 1W…Max + editable day list)
                        HistoryFullscreenButton(
                            tint = MaterialTheme.colorScheme.onSurface,
                            onClick = onOpenHistory,
                            metric = HistoryMetric.CALORIES,
                            contentDescription = "Open fullscreen calorie history"
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "$avgKcal",
                                style = MaterialTheme.typography.displaySmallCompat().copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "kcal a day",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$avgProt g protein a day",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$onTarget of ${activeDays.size} days on target",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textMuted
                            )
                        }
                    }

                    GymManeAreaChart(
                        values = weekSummaries.map { it.kcal },
                        labels = labels.ifEmpty { listOf("M", "T", "W", "T", "F", "S", "S") },
                        lineColor = c.protein,
                        targetLine = state.goals.dailyKcalGoal.toFloat(),
                        targetLabel = "${state.goals.dailyKcalGoal}",
                        highlightLastPill = false,
                        formatValue = { it.toInt().toString() }
                    )
                }
            }
        }
        }

        // BODYWEIGHT Area Chart Card (Exact GymMane card + Health Connect pull!)
        if (state.goals.showTrendCharts) {
            item {
            val recentWeights = weightLogs.sortedBy { it.dateIso }.takeLast(7)
            val latest = recentWeights.lastOrNull()
            val prev = recentWeights.dropLast(1).lastOrNull()
            val unit = if (state.goals.useMetricUnits) "kg" else "lb"
            fun fmt(kg: Float) = if (state.goals.useMetricUnits) kg else kg * 2.20462f

            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, c.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .testTag("home_weight_tile")
                    .clickable(onClick = onOpenWeightDialog)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Scale,
                                contentDescription = null,
                                tint = c.weightBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "BODYWEIGHT",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        // v1.3.0: single-icon button that opens the fullscreen weight
                        // history (chart + every weigh-in, editable with a warning)
                        HistoryFullscreenButton(
                            tint = MaterialTheme.colorScheme.onSurface,
                            onClick = onOpenHistory,
                            metric = HistoryMetric.WEIGHT,
                            contentDescription = "Open fullscreen weight history"
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = latest?.let { "%.1f".format(fmt(it.weightKg)) } ?: "—",
                                style = MaterialTheme.typography.displaySmallCompat().copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = unit,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = prev?.let { "Last weigh-in ${"%.1f".format(fmt(it.weightKg))} $unit" }
                                    ?: "Tap to log weigh-in",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "BF ${"%.1f".format(state.goals.bodyFatPct)}% • Auto-updates goals",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.textMuted
                            )
                        }
                    }

                    if (recentWeights.isNotEmpty()) {
                        GymManeAreaChart(
                            values = recentWeights.map { fmt(it.weightKg) },
                            labels = recentWeights.map { iso ->
                                runCatching {
                                    LocalDate.parse(iso.dateIso).format(DateTimeFormatter.ofPattern("d/M"))
                                }.getOrDefault("")
                            },
                            lineColor = c.weightBlue,
                            highlightLastPill = true,
                            formatValue = { "%.1f".format(it) }
                        )
                    }
                }
            }
        }
        }
    }

    // v1.3.0: warning before a meal plan is removed
    deletingMeal?.let { meal ->
        GlassConfirmDialog(
            title = "Delete this meal plan?",
            onDismiss = { deletingMeal = null },
            confirmLabel = "Delete plan",
            destructive = true,
            onConfirm = {
                onDeleteSavedMeal(meal)
                deletingMeal = null
            }
        ) {
            Text(
                text = "\"${meal.name}\" (${meal.totalKcal.toInt()} kcal) will be removed from your meal plans. Food already logged in the diary stays.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/** v1.3.0: the single-icon "open fullscreen history" button on the week / bodyweight cards. */
@Composable
private fun HistoryFullscreenButton(
    tint: Color,
    onClick: (HistoryMetric) -> Unit,
    metric: HistoryMetric,
    contentDescription: String
) {
    val c = TrackBratTokens.colors
    Surface(
        shape = CircleShape,
        color = c.cardElevated,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(34.dp)
            .clip(CircleShape)
            .testTag(if (metric == HistoryMetric.WEIGHT) "home_weight_fullscreen_button" else "home_week_fullscreen_button")
            .clickable { onClick(metric) }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Fullscreen,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun QuickCollectionCard(
    title: String,
    subtitle: String,
    watermarkIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackBratTokens.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Icon(
                imageVector = watermarkIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.10f),
                modifier = Modifier
                    .size(46.dp)
                    .align(Alignment.TopCenter)
            )
            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textMuted
                )
            }
        }
    }
}

@Composable
private fun MacroMiniPill(letter: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = CircleShape,
            color = color.copy(alpha = 0.22f),
            modifier = Modifier.size(18.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = color
                )
            }
        }
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SupplementsSectionCard(
    supplements: List<SupplementEntity>,
    takenIds: Set<Long>,
    globalShowStock: Boolean,
    onToggle: (SupplementEntity) -> Unit,
    onAdd: () -> Unit,
    onRestock: (SupplementEntity) -> Unit,
    onToggleSort: () -> Unit,
    onEdit: (SupplementEntity) -> Unit,
    onDelete: (SupplementEntity) -> Unit
) {
    val c = TrackBratTokens.colors
    val takenCount = supplements.count { it.id in takenIds }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("supplements_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SupplementTubIcon(isPowderShaker = false, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SUPPLEMENTS",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "$takenCount/${supplements.size}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        shape = CircleShape,
                        color = c.cardElevated,
                        border = BorderStroke(1.dp, c.cardBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleSort)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Sort supplements",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            supplements.forEach { supp ->
                val isTaken = supp.id in takenIds
                // v1.1: fade out consumed supplements
                val rowAlpha by animateFloatAsState(
                    targetValue = if (isTaken) 0.55f else 1f,
                    label = "supp_alpha_${supp.id}"
                )
                val rowBg by animateColorAsState(
                    targetValue = if (isTaken) c.emeraldContainer else c.cardElevated,
                    label = "supp_bg_${supp.id}"
                )
                val borderCol = if (isTaken) c.emeraldDeep else c.cardBorderSubtle
                val showLeftCounter = globalShowStock || supp.trackStock
                // v1.1: icon follows the user's choice (drink or medicine), not name guessing
                val isDrink = supp.iconType == "DRINK"
                var menuOpen by remember { mutableStateOf(false) }
                val haptic = LocalHapticFeedback.current

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = rowBg,
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = rowAlpha }
                        .clip(RoundedCornerShape(18.dp))
                        .testTag("supplement_row_${supp.id}")
                        .combinedClickable(
                            onClick = { onToggle(supp) },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuOpen = true
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SupplementTubIcon(isPowderShaker = isDrink, isBar = false, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = supp.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                // v1.1: cross out the name once consumed
                                textDecoration = if (isTaken) TextDecoration.LineThrough else TextDecoration.None
                            )
                            val subParts = buildList {
                                if (supp.dose.isNotBlank()) add(supp.dose)
                                if (showLeftCounter) add("${supp.stockCount} left")
                                // v1.1: schedule + water badges
                                when (supp.scheduleType) {
                                    "DAYS_OF_WEEK" -> {
                                        val labels = mapOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")
                                        val days = supp.scheduleDays.split(",").mapNotNull { it.trim().toIntOrNull() }
                                        add(if (days.size == 7) "daily" else days.joinToString("/") { labels[it] ?: "" })
                                    }
                                    "INTERVAL" -> if (supp.intervalDays > 1) add("every ${supp.intervalDays}d")
                                }
                                if (supp.waterWithTakeMl > 0) add("💧${supp.waterWithTakeMl}ml")
                            }.joinToString(" • ")
                            if (subParts.isNotEmpty()) {
                                Text(
                                    text = subParts,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (showLeftCounter && supp.stockCount <= supp.lowStockThreshold) {
                                        c.calories
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    textDecoration = if (isTaken) TextDecoration.LineThrough else TextDecoration.None
                                )
                            }
                        }

                        if (showLeftCounter && supp.stockCount <= supp.lowStockThreshold) {
                            TextButton(onClick = { onRestock(supp) }) {
                                Text("+30", color = c.protein, style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = if (isTaken) c.emerald else Color.Transparent,
                            border = BorderStroke(1.5.dp, if (isTaken) c.emerald else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.size(30.dp)
                        ) {
                            if (isTaken) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Taken",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // v1.2: long-press opens a frosted-glass popup card (edit/delete)
                    // instead of the old flat dropdown menu
                    if (menuOpen) {
                        androidx.compose.ui.window.Popup(
                            alignment = Alignment.Center,
                            onDismissRequest = { menuOpen = false },
                            properties = androidx.compose.ui.window.PopupProperties(
                                focusable = true,
                                dismissOnClickOutside = true
                            )
                        ) {
                            com.example.ui.components.GlassPopupCard(
                                title = supp.name,
                                accentColor = Color(supp.colorHex),
                                onEdit = { menuOpen = false; onEdit(supp) },
                                onDelete = { menuOpen = false; onDelete(supp) }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .testTag("add_supplement_button")
                    .clickable(onClick = onAdd)
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "New supplement",
                    tint = c.protein,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "New supplement",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = c.protein
                )
            }
        }
    }
}

@Composable
private fun MealPrepSectionCard(
    batches: List<MealPrepBatchEntity>,
    onNewBatch: () -> Unit,
    onLogServing: (MealPrepBatchEntity) -> Unit,
    onDeleteBatch: (Long) -> Unit
) {
    val c = TrackBratTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MEAL PREP",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                color = c.textMuted,
                modifier = Modifier.padding(start = 4.dp)
            )
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = c.cardElevated,
                border = BorderStroke(1.dp, c.cardBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(99.dp))
                    .testTag("new_meal_prep_button")
                    .clickable(onClick = onNewBatch)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New batch", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
                }
            }
        }

        if (batches.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, c.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onNewBatch)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MealPrepBowlIcon()
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Cooked a big batch? Log it once and then just tap whenever you eat a serving.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            batches.forEach { batch ->
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, c.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MealPrepBowlIcon(modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = batch.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${batch.remainingServings}/${batch.totalServings} left • ${batch.kcalPerServing.toInt()} kcal • ${batch.proteinPerServing.toInt()}g P",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (batch.remainingServings > 0) {
                            TextButton(onClick = { onLogServing(batch) }) {
                                Text("Log 1", color = c.ctaBackground)
                            }
                        }
                        IconButton(onClick = { onDeleteBatch(batch.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete batch", tint = c.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MealPlansSectionCard(
    savedMeals: List<SavedMealEntity>,
    onNewPlan: () -> Unit,
    onLogMeal: (SavedMealEntity) -> Unit,
    onDeleteMeal: (SavedMealEntity) -> Unit = {}
) {
    val c = TrackBratTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MEAL PLANS",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                color = c.textMuted,
                modifier = Modifier.padding(start = 4.dp)
            )
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = c.cardElevated,
                border = BorderStroke(1.dp, c.cardBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(99.dp))
                    .clickable(onClick = onNewPlan)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New plan", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
                }
            }
        }

        if (savedMeals.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, c.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onNewPlan)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = c.proteinContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = c.protein, modifier = Modifier.size(22.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "Plan your meals like routines, then log a whole meal with one tap.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            savedMeals.take(3).forEach { meal ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, c.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onLogMeal(meal) }
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(meal.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onBackground)
                            Text(
                                "${meal.totalKcal.toInt()} kcal • ${meal.totalProteinG.toInt()}g P • ${meal.totalCarbsG.toInt()}g C • ${meal.totalFatG.toInt()}g F",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("Log", style = MaterialTheme.typography.labelLarge, color = c.protein)
                        // v1.3.0: direct delete (asks for confirmation)
                        IconButton(onClick = { onDeleteMeal(meal) }, modifier = Modifier.testTag("meal_plan_delete_${meal.id}")) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete meal plan ${meal.name}",
                                tint = c.textMuted,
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
private fun InDetailRingCard(
    title: String,
    valueText: String,
    unit: String,
    goalText: String,
    progress: Float,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    val c = TrackBratTokens.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DetailRingDial(
                progress = progress,
                accentColor = accent,
                icon = icon,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = c.textMuted,
                    maxLines = 1
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Text(
                    text = goalText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ProteinQualityGymCard(profile: ProteinProfileSummary) {
    val c = TrackBratTokens.colors
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("protein_profile_card")
            .clickable(enabled = profile.totalProteinG > 0f) { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Biotech,
                        contentDescription = null,
                        tint = c.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "PROTEIN QUALITY",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                        color = c.textMuted
                    )
                }
                if (profile.totalProteinG > 0f) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "Toggle breakdown",
                        tint = c.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (profile.totalProteinG <= 0.1f) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.weight(0.45f),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Biotech,
                            contentDescription = "Protein amino helix",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(0.55f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .height(3.dp)
                                .background(MaterialTheme.colorScheme.onBackground, RoundedCornerShape(99.dp))
                        )
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = c.cardElevated
                        ) {
                            Text(
                                text = "No data yet",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "Log foods from the database to see your amino acids.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textMuted
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${profile.avgQualityScore}",
                                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = " / 100",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textMuted,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                        Text(
                            text = "DIAAS ${"%.2f".format(profile.avgDiaas)} • PDCAAS ${"%.2f".format(profile.avgPdcaas)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${profile.effectiveQualityProteinG.toInt()} g bio-active",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = c.emerald
                        )
                        Text(
                            text = "${"%.1f".format(profile.totalLeucineG)} g leucine",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textMuted
                        )
                    }
                }

                // Matte stacked amino quality bar
                val total = profile.totalProteinG.coerceAtLeast(1f)
                val order = listOf(
                    ProteinCategory.DAIRY_WHEY,
                    ProteinCategory.COMPLETE_ANIMAL,
                    ProteinCategory.PLANT_COMPLETE,
                    ProteinCategory.PLANT_COMPLEMENT,
                    ProteinCategory.COLLAGEN,
                    ProteinCategory.LOW_PROTEIN
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(c.cardElevated)
                ) {
                    order.forEach { cat ->
                        val g = profile.byCategory[cat] ?: 0f
                        if (g > 0.2f) {
                            Box(
                                modifier = Modifier
                                    .weight((g / total).coerceAtLeast(0.02f))
                                    .height(8.dp)
                                    .background(proteinCategoryColor(cat))
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = expanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        order.forEach { cat ->
                            val g = profile.byCategory[cat] ?: 0f
                            if (g > 0.1f) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(cat.displayName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${g.toInt()}g (${((g / total) * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onBackground)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.material3.Typography.headlineSmallIfAvailable() =
    titleLarge.copy(fontSize = 20.sp)

@Composable
private fun androidx.compose.material3.Typography.displaySmallCompat() =
    headlineMedium.copy(fontSize = 26.sp)
