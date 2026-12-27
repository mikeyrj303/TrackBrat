package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.DaySummary
import com.example.ui.theme.TrackBratTokens
import java.time.LocalDate

/**
 * Exact GymMane 7-day circular ring date strip shown above the Total Nutrition Profile card.
 */
@Composable
fun WeekProgressDayStrip(
    selectedDate: LocalDate,
    weekSummaries: List<DaySummary>,
    dailyKcalGoal: Int,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackBratTokens.colors
    val today = LocalDate.now()
    val startOfWeek = today.minusDays(5) // Shows 5 past days, Today, and tomorrow (7 items matching screenshot)
    val days = (0..6).map { startOfWeek.plusDays(it.toLong()) }
    val kcalByDate = weekSummaries.associateBy({ it.dateIso }, { it.kcal })

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        days.forEach { day ->
            val selected = day == selectedDate
            val isToday = day == today
            val dayKcal = kcalByDate[day.toString()] ?: 0f
            val ratio = (dayKcal / dailyKcalGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
            val topLabel = if (isToday) "Today" else day.dayOfWeek.name.first().toString()

            Column(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .testTag("week_strip_day_${day}")
                    .clickable { onSelectDate(day) }
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = topLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isToday || selected) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 11.sp
                    ),
                    color = if (isToday || selected) MaterialTheme.colorScheme.onBackground else c.textMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Surface(
                            shape = CircleShape,
                            color = c.ctaBackground,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = c.ctaContent
                                )
                            }
                        }
                    } else {
                        // v1.2.1: recessed ring track follows the theme (the old fixed
                        // graphite hex read as a near-black ring on the white Daylight card)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val trackColor = c.cardElevated
                            val stroke = 2.6.dp.toPx()
                            val inset = stroke / 2f + 1.dp.toPx()
                            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                            val arcTopLeft = Offset(inset, inset)
                            if (day.isBefore(today) || isToday) {
                                drawArc(
                                    color = trackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = Stroke(width = stroke)
                                )
                            }
                            if (ratio > 0.01f) {
                                drawArc(
                                    color = c.protein,
                                    startAngle = -90f,
                                    sweepAngle = ratio * 360f,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                            }
                        }
                        Text(
                            text = day.dayOfMonth.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (dayKcal > 0f || isToday) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = when {
                                // v1.2.1: future days used a 65% faded muted tone that measured
                                // ~1.9:1 on the white Daylight card — barely visible dates.
                                day.isAfter(today) -> c.textMuted
                                else -> MaterialTheme.colorScheme.onBackground
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Exact GymMane Total Nutrition Profile hero card with thick matte copper Remaining ring,
 * Eaten & Burned side readouts, and 3-column Carbs / Protein / Fat horizontal bars.
 */
@Composable
fun TotalNutritionProfileCard(
    eatenKcal: Int,
    burnedKcal: Int,
    effectiveGoalKcal: Int,
    remainingKcal: Int,
    carbsG: Float,
    carbsGoalG: Int,
    proteinG: Float,
    proteinGoalG: Int,
    fatG: Float,
    fatGoalG: Int,
    modifier: Modifier = Modifier
) {
    val c = TrackBratTokens.colors
    val kcalProgress by animateFloatAsState(
        targetValue = (eatenKcal.toFloat() / effectiveGoalKcal.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "hero_kcal_ring"
    )
    val isOver = remainingKcal < 0
    val ringColor = if (isOver) c.calories else c.protein

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("total_nutrition_profile_card")
    ) {
        // v1.1: frosted-glass sheen over the hero card (gradient-only, no blur cost).
        // One wrapper Box stacks the sheen layers and the content.
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(c.glassTint, Color.Transparent),
                            startY = 0f,
                            endY = Float.POSITIVE_INFINITY
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(c.glassHighlight, Color.Transparent),
                            startY = 0f,
                            endY = 7f
                        )
                    )
            )
            Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Top Row: Eaten | Large Remaining Ring | Burned
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restaurant,
                        contentDescription = "Eaten calories",
                        tint = c.protein,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "$eatenKcal",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Eaten",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textMuted
                    )
                }

                // Thick Recessed Remaining Ring
                Box(
                    modifier = Modifier.size(164.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // v1.2.1: recessed track tone now theme-aware (was 0xFF232326,
                    // a glare-black ring on white cards in the Daylight theme)
                    val trackTone = MaterialTheme.colorScheme.surfaceDim
                    val grooveTone = MaterialTheme.colorScheme.surface
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 15.dp.toPx()
                        val inset = stroke / 2f + 2.dp.toPx()
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                        val arcTopLeft = Offset(inset, inset)

                        // Subtle recessed dark track (v1.2.1: theme-following)
                        drawArc(
                            color = trackTone,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        // Thin hairline groove inside track
                        drawArc(
                            color = grooveTone.copy(alpha = 0.35f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset - stroke * 0.45f, inset - stroke * 0.45f),
                            size = Size(arcSize.width + stroke * 0.9f, arcSize.height + stroke * 0.9f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                        if (kcalProgress > 0.005f) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        ringColor.copy(alpha = 0.72f),
                                        ringColor,
                                        ringColor
                                    )
                                ),
                                startAngle = -90f,
                                sweepAngle = kcalProgress * 360f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isOver) "Over" else "Remaining",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textMuted
                        )
                        Text(
                            text = "${kotlin.math.abs(remainingKcal)}",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 34.sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "of $effectiveGoalKcal kcal",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textMuted
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = "Burned calories",
                        tint = c.carbs,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "$burnedKcal",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Burned",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textMuted
                    )
                }
            }

            // Bottom 3-Column Macro Bars: Carbs | Protein | Fat
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HeroMacroBar(
                    label = "Carbs",
                    value = carbsG.toInt(),
                    goal = carbsGoalG,
                    color = c.carbs,
                    icon = Icons.Rounded.Eco,
                    modifier = Modifier.weight(1f)
                )
                HeroMacroBar(
                    label = "Protein",
                    value = proteinG.toInt(),
                    goal = proteinGoalG,
                    color = c.protein,
                    icon = Icons.Rounded.Egg,
                    modifier = Modifier.weight(1f)
                )
                HeroMacroBar(
                    label = "Fat",
                    value = fatG.toInt(),
                    goal = fatGoalG,
                    color = c.emerald,
                    icon = Icons.Rounded.WaterDrop,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        } // end wrapper Box (glass sheen)
    }
}

@Composable
private fun HeroMacroBar(
    label: String,
    value: Int,
    goal: Int,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val c = TrackBratTokens.colors
    val pct by animateFloatAsState(
        targetValue = (value.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "hero_macro_$label"
    )
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "$value",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "/${goal}g",
                style = MaterialTheme.typography.labelSmall,
                color = c.textMuted
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(MaterialTheme.colorScheme.surfaceDim)
        ) {
            if (pct > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(pct)
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(color)
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

/**
 * Exact GymMane "What did you eat?" pill search bar with adjacent circular + button.
 */
@Composable
fun QuickSearchBarRow(
    onSearchClick: () -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = TrackBratTokens.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(99.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, c.cardBorder),
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .clip(RoundedCornerShape(99.dp))
                .testTag("home_quick_search_bar")
                .clickable(onClick = onSearchClick)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search foods",
                    tint = c.textMuted,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "What did you eat?",
                    style = MaterialTheme.typography.bodyLarge,
                    color = c.textMuted
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, c.cardBorder),
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .testTag("home_quick_add_circle")
                .clickable(onClick = onAddClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Create custom food",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
