package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.FoodItemEntity
import com.example.data.model.FoodSource
import com.example.data.model.MealType
import com.example.data.model.ProteinCategory
import com.example.ui.FoodSearchUiState
import com.example.ui.SearchFilter
import com.example.ui.components.ProteinQualityPill
import com.example.ui.components.SourceBadgePill
import com.example.ui.theme.TrackBratTokens

@Composable
fun FoodSearchScreen(
    searchState: FoodSearchUiState,
    targetMeal: MealType,
    offlineFoods: List<FoodItemEntity>,
    favoriteFoods: List<FoodItemEntity>,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    onSelectTargetMeal: (MealType) -> Unit,
    onOpenScanner: () -> Unit,
    onOpenCreateCustom: () -> Unit,
    onFoodClick: (FoodItemEntity) -> Unit,
    onToggleFavorite: (FoodItemEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackBratTokens.colors
    val hasQuery = searchState.query.isNotBlank()

    val displayedLocal = if (!hasQuery) {
        when (searchState.activeFilter) {
            SearchFilter.FAVORITES -> favoriteFoods
            SearchFilter.HIGH_PROTEIN -> offlineFoods.filter { it.proteinPer100g >= 15f }
            else -> offlineFoods
        }
    } else {
        when (searchState.activeFilter) {
            SearchFilter.FAVORITES -> searchState.localResults.filter { it.isFavorite }
            SearchFilter.HIGH_PROTEIN -> searchState.localResults.filter { it.proteinPer100g >= 15f }
            else -> searchState.localResults
        }
    }

    val displayedRemote = when (searchState.activeFilter) {
        SearchFilter.OFFLINE, SearchFilter.FAVORITES -> emptyList()
        SearchFilter.HIGH_PROTEIN -> searchState.remoteResults.filter { it.proteinPer100g >= 15f }
        SearchFilter.ALL -> searchState.remoteResults
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("search_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Add to ${targetMeal.displayName}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Open Food Facts + Offline Library",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onOpenCreateCustom,
                modifier = Modifier.testTag("search_create_custom_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Create custom food",
                    tint = c.emerald
                )
            }
        }

        // Search input with direct Barcode Scanner action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchState.query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = "Search foods, brands, or barcode",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = c.emerald
                    )
                },
                trailingIcon = {
                    if (searchState.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onQueryChange(searchState.query) }),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedBorderColor = c.emerald,
                    unfocusedBorderColor = c.cardBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("food_search_input")
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = c.emeraldContainer,
                border = BorderStroke(1.dp, c.emerald.copy(alpha = 0.5f)),
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .testTag("search_barcode_button")
                    .clickable(onClick = onOpenScanner)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = "Scan barcode",
                        tint = c.emerald,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Meal selector strip + Search filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MealType.entries.forEach { mt ->
                FilterChip(
                    selected = targetMeal == mt,
                    onClick = { onSelectTargetMeal(mt) },
                    label = { Text(mt.displayName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = c.emeraldContainer,
                        selectedLabelColor = c.emerald
                    )
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            SearchFilter.entries.forEach { filter ->
                FilterChip(
                    selected = searchState.activeFilter == filter,
                    onClick = { onSelectFilter(filter) },
                    label = { Text(filter.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = c.waterContainer,
                        selectedLabelColor = c.water
                    )
                )
            }
        }

        if (searchState.remoteError != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = c.carbsContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = c.carbs,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = searchState.remoteError,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.carbs
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (displayedLocal.isNotEmpty()) {
                item {
                    SectionLabel(
                        title = if (hasQuery) "Saved Offline Matches" else "Offline Library & Staples",
                        icon = Icons.Rounded.OfflinePin,
                        tint = c.emerald,
                        count = displayedLocal.size
                    )
                }
                items(displayedLocal, key = { "loc_${it.id}" }) { food ->
                    FoodResultCard(
                        food = food,
                        onClick = { onFoodClick(food) },
                        onToggleFavorite = { onToggleFavorite(food) }
                    )
                }
            }

            if (hasQuery && searchState.activeFilter != SearchFilter.OFFLINE && searchState.activeFilter != SearchFilter.FAVORITES) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionLabel(
                            title = "Open Food Facts Database",
                            icon = Icons.Rounded.Public,
                            tint = c.water,
                            count = if (searchState.isSearchingRemote) null else displayedRemote.size
                        )
                        if (searchState.isSearchingRemote) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = c.water
                            )
                        }
                    }
                }
                items(displayedRemote, key = { "rem_${it.id}" }) { food ->
                    FoodResultCard(
                        food = food,
                        onClick = { onFoodClick(food) },
                        onToggleFavorite = { onToggleFavorite(food) }
                    )
                }

                if (!searchState.isSearchingRemote && displayedRemote.isEmpty() && displayedLocal.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, c.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No matches for \"${searchState.query}\"",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Scan the barcode or create a custom food — it's saved offline forever.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    count: Int?
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = tint
        )
        if (count != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "($count)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun FoodResultCard(
    food: FoodItemEntity,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackBratTokens.colors
    val src = FoodSource.fromName(food.source)
    val cat = ProteinCategory.fromName(food.proteinCategory)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .testTag("food_card_${food.id}")
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Unified 3D food sticker (bundled GymMane offline photo, cached local file, or live Open Food Facts URL)
            com.example.ui.components.FoodStickerImage(
                imageUrl = food.imageUrl,
                name = food.name,
                size = 54.dp,
                tilt = true,
                shadow = true
            )
            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = food.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        if (food.brand.isNotBlank()) {
                            append(food.brand)
                            append(" • ")
                        }
                        append("${food.kcalPer100g.toInt()} kcal/100g")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "P ${"%.1f".format(food.proteinPer100g)}g",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.protein
                    )
                    Text(
                        text = "C ${"%.1f".format(food.carbsPer100g)}g",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.carbs
                    )
                    Text(
                        text = "F ${"%.1f".format(food.fatPer100g)}g",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.fat
                    )
                    ProteinQualityPill(score = food.proteinQualityScore, category = cat, compact = true)
                    if (food.isCachedOffline) {
                        SourceBadgePill(label = if (src == FoodSource.CUSTOM) "Custom" else "Offline", tint = c.emerald)
                    } else if (src == FoodSource.OPEN_FOOD_FACTS) {
                        SourceBadgePill(label = "OFF", tint = c.water)
                    }
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("fav_toggle_${food.id}")
            ) {
                Icon(
                    imageVector = if (food.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (food.isFavorite) "Remove favorite" else "Save favorite",
                    tint = if (food.isFavorite) c.fat else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
