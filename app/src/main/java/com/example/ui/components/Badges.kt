package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ProteinCategory
import com.example.ui.theme.TrackBratTokens

@Composable
fun proteinCategoryColor(category: ProteinCategory): Color {
    val c = TrackBratTokens.colors
    return when (category) {
        ProteinCategory.DAIRY_WHEY -> c.protein
        ProteinCategory.COMPLETE_ANIMAL -> c.emerald
        ProteinCategory.PLANT_COMPLETE -> c.water
        ProteinCategory.PLANT_COMPLEMENT -> c.carbs
        ProteinCategory.COLLAGEN -> c.fat
        ProteinCategory.LOW_PROTEIN -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@Composable
fun proteinScoreColor(score: Int): Color {
    val c = TrackBratTokens.colors
    return when {
        score >= 85 -> c.emerald
        score >= 68 -> c.water
        score >= 45 -> c.carbs
        else -> c.fat
    }
}

@Composable
fun ProteinQualityPill(
    score: Int,
    category: ProteinCategory? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tint = proteinScoreColor(score)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(99.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 2.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = tint,
                modifier = Modifier.size(if (compact) 5.dp else 6.dp)
            ) {}
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (category != null && !compact) "PQ $score • ${category.shortLabel}" else "PQ $score",
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SourceBadgePill(
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = tint.copy(alpha = 0.13f)
    ) {
        Box(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1
            )
        }
    }
}
