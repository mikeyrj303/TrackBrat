package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DailyVitaminBreakdown
import com.example.data.model.DailyVitaminsSummary
import com.example.ui.theme.TrackBratTokens

/**
 * Personalized Daily Vitamins & Minerals card integrating food estimates
 * and checked-off supplements against NIH/DRI targets personalized by
 * sex, age, bodyweight, and activity level.
 */
@Composable
fun DailyVitaminsCard(
    summary: DailyVitaminsSummary,
    modifier: Modifier = Modifier
) {
    val c = TrackBratTokens.colors
    var expanded by remember { mutableStateOf(false) }

    val shownItems = if (expanded) summary.items else summary.items.take(6)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_vitamins_card")
            .clip(RoundedCornerShape(24.dp))
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Medication,
                        contentDescription = null,
                        tint = c.emerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "DAILY VITAMINS & MINERALS",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                        color = c.textMuted
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = c.cardElevated
                    ) {
                        Text(
                            text = "${summary.avgCoveragePct}% avg",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (summary.avgCoveragePct >= 75) c.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Show fewer vitamins" else "Show all vitamins",
                        tint = c.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Two-column compact matte progress grid
            shownItems.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { item ->
                        VitaminProgressTile(
                            item = item,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        LegendDot(c.carbs, "From foods")
                        LegendDot(c.emerald, "From supplements")
                    }
                    Text(
                        text = summary.targetNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textMuted
                    )
                }
            }

            if (!expanded) {
                Text(
                    text = "${summary.onTargetCount} of ${summary.items.size} at ≥80% • Tap for all 12 & food/supp split",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textMuted
                )
            }
        }
    }
}

@Composable
private fun VitaminProgressTile(
    item: DailyVitaminBreakdown,
    modifier: Modifier = Modifier
) {
    val c = TrackBratTokens.colors
    val target = item.target.coerceAtLeast(0.1f)
    val foodFrac by animateFloatAsState(
        targetValue = (item.fromFood / target).coerceIn(0f, 1f),
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "vit_food_${item.nutrient.name}"
    )
    val suppFrac by animateFloatAsState(
        targetValue = (item.fromSupplements / target).coerceIn(0f, (1f - (item.fromFood / target).coerceIn(0f, 1f))),
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "vit_supp_${item.nutrient.name}"
    )

    val valueStr = if (item.total < 10f && item.total > 0f) "%.1f".format(item.total) else "${item.total.toInt()}"
    val targetStr = if (item.target < 10f) "%.1f".format(item.target) else "${item.target.toInt()}"
    val pctColor = when {
        item.progress >= 0.8f -> c.emerald
        item.progress >= 0.4f -> c.carbs
        else -> c.textMuted
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(c.cardElevated.copy(alpha = 0.65f))
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.nutrient.shortName,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${item.pct.coerceAtMost(500)}%",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = pctColor
            )
        }

        // Stacked food + supplement progress bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(Color(0xFF2B2B30))
        ) {
            if (foodFrac > 0.005f) {
                Box(
                    modifier = Modifier
                        .weight(foodFrac)
                        .height(5.dp)
                        .background(c.carbs)
                )
            }
            if (suppFrac > 0.005f) {
                Box(
                    modifier = Modifier
                        .weight(suppFrac)
                        .height(5.dp)
                        .background(c.emerald)
                )
            }
            val rem = (1f - foodFrac - suppFrac).coerceAtLeast(0f)
            if (rem > 0.005f) {
                Spacer(modifier = Modifier.weight(rem))
            }
        }

        Text(
            text = "$valueStr / $targetStr ${item.nutrient.unit}",
            style = MaterialTheme.typography.labelSmall,
            color = c.textMuted
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val c = TrackBratTokens.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = c.textMuted)
    }
}
