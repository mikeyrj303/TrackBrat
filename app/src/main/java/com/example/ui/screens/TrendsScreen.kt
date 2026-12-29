package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.WeightLogEntity
import com.example.data.prefs.UserGoals
import com.example.ui.DaySummary
import com.example.ui.components.BarTrendChart
import com.example.ui.components.LineTrendChart
import com.example.ui.components.MacroDonutChart
import com.example.ui.theme.TrackBratTokens

@Composable
fun TrendsScreen(
    summaries: List<DaySummary>,
    rangeDays: Int,
    goals: UserGoals,
    weightLogs: List<WeightLogEntity>,
    onSelectRange: (Int) -> Unit,
    onLogWeight: () -> Unit,
    modifier: Modifier = Modifier,
    // v1.3.0: fullscreen weight history + scroll-to-top support from the tab bar
    onOpenHistory: (HistoryMetric) -> Unit = {},
    listState: LazyListState = rememberLazyListState()
) {
    val c = TrackBratTokens.colors
    val activeDays = summaries.filter { it.kcal > 0f }
    val avgKcal = if (activeDays.isNotEmpty()) activeDays.map { it.kcal }.average().toFloat() else 0f
    val avgProtein = if (activeDays.isNotEmpty()) activeDays.map { it.proteinG }.average().toFloat() else 0f
    val avgQuality = if (activeDays.isNotEmpty()) activeDays.map { it.avgQualityScore }.average().toInt() else 0
    val avgWater = if (summaries.isNotEmpty()) {
        val wDays = summaries.filter { it.waterMl > 0 }
        if (wDays.isNotEmpty()) wDays.map { it.waterMl }.average().toInt() else 0
    } else 0
    val streak = summaries.reversed().takeWhile { it.kcal > 0f || it.waterMl > 0 }.count()

    val totalP = summaries.sumOf { it.proteinG.toDouble() }.toFloat()
    val totalC = summaries.sumOf { it.carbsG.toDouble() }.toFloat()
    val totalF = summaries.sumOf { it.fatG.toDouble() }.toFloat()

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
                        text = "Trends",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Nutrition, quality & Health Connect metrics",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(7, 14, 30).forEach { days ->
                        FilterChip(
                            selected = rangeDays == days,
                            onClick = { onSelectRange(days) },
                            label = { Text("${days}D") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = c.emeraldContainer,
                                selectedLabelColor = c.emerald
                            ),
                            modifier = Modifier.testTag("trend_range_${days}d")
                        )
                    }
                }
            }
        }

        // KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TrendKpiCard("Avg kcal", "${avgKcal.toInt()}", "target ${goals.dailyKcalGoal}", c.emerald, Modifier.weight(1f))
                TrendKpiCard("Avg Protein", "${avgProtein.toInt()}g", "PQ $avgQuality", c.protein, Modifier.weight(1f))
                TrendKpiCard("Streak", "${streak}d", "logged", c.carbs, Modifier.weight(1f))
            }
        }

        // Calories vs Goal + Burn chart
        item {
            TrendCard(
                title = "Calories vs Goal",
                subtitle = "Dashed line = daily target • orange dots = HC workout burn",
                accent = c.emerald
            ) {
                BarTrendChart(
                    values = summaries.map { it.kcal },
                    goalLine = goals.dailyKcalGoal.toFloat(),
                    barColor = c.emerald,
                    secondaryValues = summaries.map { it.burnedKcal },
                    secondaryColor = c.calories,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }
        }

        // Macro Split Donut
        item {
            TrendCard(
                title = "Macro Distribution",
                subtitle = "Period energy split across Protein, Carbs & Fat",
                accent = c.protein
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MacroDonutChart(
                        proteinG = totalP,
                        carbsG = totalC,
                        fatG = totalF,
                        proteinColor = c.protein,
                        carbsColor = c.carbs,
                        fatColor = c.fat,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val macroKcal = (totalP * 4 + totalC * 4 + totalF * 9).coerceAtLeast(1f)
                        MacroLegendRow("Protein", "${((totalP * 4 / macroKcal) * 100).toInt()}%", "${totalP.toInt()}g total", c.protein)
                        MacroLegendRow("Carbs", "${((totalC * 4 / macroKcal) * 100).toInt()}%", "${totalC.toInt()}g total", c.carbs)
                        MacroLegendRow("Fat", "${((totalF * 9 / macroKcal) * 100).toInt()}%", "${totalF.toInt()}g total", c.fat)
                    }
                }
            }
        }

        // Effective Protein Trend
        item {
            TrendCard(
                title = "Bioavailable Protein Trend",
                subtitle = "Quality-adjusted protein (DIAAS weighted) vs target",
                accent = c.protein
            ) {
                LineTrendChart(
                    points = summaries.map { it.effectiveProteinG },
                    lineColor = c.protein,
                    fillColor = c.protein,
                    goalLine = goals.proteinGoalG.toFloat()
                )
            }
        }

        // Body Weight Trend (Local + Health Connect)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, c.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MonitorWeight,
                                contentDescription = null,
                                tint = c.water,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Body Weight",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Includes Health Connect weigh-ins",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // v1.3.0: fullscreen weight history (chart ranges + editable weigh-ins)
                            Surface(
                                shape = CircleShape,
                                color = c.cardElevated,
                                border = BorderStroke(1.dp, c.cardBorder),
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .testTag("trends_weight_fullscreen_button")
                                    .clickable { onOpenHistory(HistoryMetric.WEIGHT) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Fullscreen,
                                        contentDescription = "Open fullscreen weight history",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            TextButton(onClick = onLogWeight) {
                                Icon(imageVector = Icons.Rounded.Add, contentDescription = null, tint = c.water, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("Log", color = c.water)
                            }
                        }
                    }

                    val chronological = weightLogs.sortedBy { it.dateIso }.takeLast(rangeDays.coerceAtLeast(10))
                    if (chronological.isEmpty()) {
                        Text(
                            text = "No weight entries yet. Connect Google Health Connect or tap Log to start tracking your trend.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        val pts = chronological.map {
                            if (goals.useMetricUnits) it.weightKg else it.weightKg * 2.20462f
                        }
                        val target = if (goals.useMetricUnits) goals.targetWeightKg else goals.targetWeightKg * 2.20462f
                        val unit = if (goals.useMetricUnits) "kg" else "lb"
                        LineTrendChart(
                            points = pts,
                            lineColor = c.water,
                            fillColor = c.water,
                            goalLine = target
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Latest: ${"%.1f".format(pts.last())} $unit", style = MaterialTheme.typography.labelMedium, color = c.water)
                            Text("Goal: ${"%.1f".format(target)} $unit", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Hydration trend
        item {
            TrendCard(
                title = "Hydration Trend",
                subtitle = "Average logged: ${"%.2f".format(avgWater / 1000f)} L / day",
                accent = c.water
            ) {
                BarTrendChart(
                    values = summaries.map { it.waterMl.toFloat() },
                    goalLine = goals.waterGoalMl.toFloat(),
                    barColor = c.water,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }
        }
    }
}

@Composable
private fun TrendKpiCard(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TrendCard(
    title: String,
    subtitle: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    val c = TrackBratTokens.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = accent, modifier = Modifier.size(8.dp)) {}
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun MacroLegendRow(label: String, pct: String, grams: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = color, modifier = Modifier.size(10.dp)) {}
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = "$label • $pct",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = grams,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
