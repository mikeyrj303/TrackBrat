package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FoodItemEntity
import com.example.data.local.SavedMealEntity
import com.example.ui.components.ProteinQualityPill
import com.example.ui.theme.TrackBratTokens

@Composable
fun FoodsLibraryScreen(
    offlineFoods: List<FoodItemEntity>,
    favoriteFoods: List<FoodItemEntity>,
    customFoods: List<FoodItemEntity>,
    savedMeals: List<SavedMealEntity>,
    onOpenSearch: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenCreateCustom: () -> Unit,
    onFoodClick: (FoodItemEntity) -> Unit,
    onToggleFavoriteFood: (FoodItemEntity) -> Unit,
    onLogSavedMeal: (SavedMealEntity) -> Unit,
    onToggleFavoriteMeal: (SavedMealEntity) -> Unit,
    onDeleteSavedMeal: (Long) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    val c = TrackBratTokens.colors
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Offline (${offlineFoods.size})", "Favorites (${favoriteFoods.size})", "Meals (${savedMeals.size})", "Custom (${customFoods.size})")

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Food Library",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "All logged foods are cached locally for offline use",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenCreateCustom,
                    modifier = Modifier.testTag("library_create_custom_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Create custom food",
                        tint = c.emerald
                    )
                }
            }
        }

        // Quick Search & Barcode launcher bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, c.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .testTag("library_search_bar")
                        .clickable(onClick = onOpenSearch)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = c.emerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Search Open Food Facts…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = c.emeraldContainer,
                    border = BorderStroke(1.dp, c.emerald.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .testTag("library_scan_button")
                        .clickable(onClick = onOpenScanner)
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

        // Segmented filter tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = c.emeraldContainer,
                            selectedLabelColor = c.emerald
                        )
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> items(offlineFoods, key = { "lib_off_${it.id}" }) { food ->
                FoodResultCard(
                    food = food,
                    onClick = { onFoodClick(food) },
                    onToggleFavorite = { onToggleFavoriteFood(food) }
                )
            }
            1 -> {
                if (favoriteFoods.isEmpty()) {
                    item {
                        EmptyLibraryNotice("Tap the heart icon on any food to pin it here for instant offline access.")
                    }
                } else {
                    items(favoriteFoods, key = { "lib_fav_${it.id}" }) { food ->
                        FoodResultCard(
                            food = food,
                            onClick = { onFoodClick(food) },
                            onToggleFavorite = { onToggleFavoriteFood(food) }
                        )
                    }
                }
            }
            2 -> {
                if (savedMeals.isEmpty()) {
                    item {
                        EmptyLibraryNotice("In Diary or Home, tap Save Meal to bundle any meal into a 1-tap reusable combo.")
                    }
                } else {
                    items(savedMeals, key = { "lib_meal_${it.id}" }) { meal ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, c.emerald.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restaurant,
                                    contentDescription = null,
                                    tint = c.emerald,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = meal.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "${meal.totalKcal.toInt()} kcal • ${meal.totalProteinG.toInt()}g P • ${meal.totalCarbsG.toInt()}g C • ${meal.totalFatG.toInt()}g F",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    ProteinQualityPill(score = meal.avgProteinQuality, compact = true)
                                }
                                IconButton(onClick = { onToggleFavoriteMeal(meal) }) {
                                    Icon(
                                        imageVector = if (meal.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Favorite meal",
                                        tint = if (meal.isFavorite) c.fat else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteSavedMeal(meal.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete meal",
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = { onLogSavedMeal(meal) },
                            colors = ButtonDefaults.buttonColors(containerColor = c.ctaBackground, contentColor = c.ctaContent),
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Log \"${meal.name}\" Now")
                        }
                    }
                }
            }
            3 -> {
                if (customFoods.isEmpty()) {
                    item {
                        EmptyLibraryNotice("Tap + above to create custom offline foods with your own macros and protein quality source.")
                    }
                } else {
                    items(customFoods, key = { "lib_cust_${it.id}" }) { food ->
                        FoodResultCard(
                            food = food,
                            onClick = { onFoodClick(food) },
                            onToggleFavorite = { onToggleFavoriteFood(food) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryNotice(message: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, TrackBratTokens.colors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp)
        )
    }
}
