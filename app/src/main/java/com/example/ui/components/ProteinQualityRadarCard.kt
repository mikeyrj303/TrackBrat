package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EssentialAminoAcid
import com.example.data.model.ProteinCategory
import com.example.ui.ProteinProfileSummary
import com.example.ui.theme.TrackBratTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Exact Jetpack Compose port of GymMane's open-source Protein Quality card
 * with the 9-axis Essential Amino Acid radar chart (His, Ile, Leu, Lys, SAA, AAA, Thr, Trp, Val),
 * limiting amino indicator, verdict pill, and Animal vs Plant split bar.
 */
@Composable
fun ProteinQualityRadarCard(
    profile: ProteinProfileSummary,
    modifier: Modifier = Modifier
) {
    val c = TrackBratTokens.colors
    var expanded by remember { mutableStateOf(false) }

    val hasScores = profile.aminoScores.size == EssentialAminoAcid.entries.size
    val worstScore = if (hasScores) (profile.aminoScores.minOrNull() ?: 0f) else 0f
    val qualityColor = when {
        !hasScores -> c.textMuted
        worstScore >= 1.0f -> c.emerald
        worstScore >= 0.8f -> c.carbs
        else -> c.dangerMuted
    }
    val verdict = when {
        !hasScores -> "No data yet"
        worstScore >= 1.0f -> "Complete"
        worstScore >= 0.8f -> "Almost complete"
        else -> "Incomplete"
    }

    val animProgress by animateFloatAsState(
        targetValue = if (hasScores) 1f else 0f,
        animationSpec = tween(850, easing = FastOutSlowInEasing),
        label = "amino_radar_progress"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, c.cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("protein_profile_card")
            .clip(RoundedCornerShape(24.dp))
            .clickable(enabled = profile.totalProteinG > 0.1f) { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Biotech,
                        contentDescription = null,
                        tint = qualityColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = "PROTEIN QUALITY",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                        color = c.textMuted
                    )
                }
                if (profile.totalProteinG > 0.1f) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "Toggle breakdown",
                        tint = c.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(172.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (!hasScores) {
                        Icon(
                            imageVector = Icons.Rounded.Biotech,
                            contentDescription = "Amino acid DNA helix",
                            tint = c.cardBorder,
                            modifier = Modifier.size(56.dp)
                        )
                    } else {
                        AminoRadarChart(
                            scores = profile.aminoScores,
                            limitingIndex = profile.limitingAmino?.ordinal ?: -1,
                            progress = animProgress,
                            toneColor = qualityColor,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!hasScores) {
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .height(3.dp)
                                .background(MaterialTheme.colorScheme.onBackground, RoundedCornerShape(99.dp))
                        )
                    } else {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${(worstScore.coerceIn(0f, 1.5f) * 100f).roundToInt().coerceAtMost(100)}",
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = 38.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = " /100",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.textMuted,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (!hasScores) c.cardElevated else qualityColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = verdict,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (!hasScores) MaterialTheme.colorScheme.onSurfaceVariant else qualityColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Text(
                        text = when {
                            !hasScores -> "Log foods from the database to see your amino acids."
                            profile.limitingAmino == null -> "All 9 essential amino acids covered today."
                            else -> "Limiting: ${profile.limitingAmino.fullName}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textMuted
                    )
                }
            }

            if (profile.totalProteinG > 0.1f) {
                val total = profile.totalProteinG.coerceAtLeast(0.1f)
                val animalFrac = (profile.animalProteinG / total).coerceIn(0f, 1f)
                val plantFrac = (profile.plantProteinG / total).coerceIn(0f, 1f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(c.cardElevated)
                ) {
                    // v1.2.1: animal / plant split now uses the dedicated colour-blind-safe
                    // source tokens (orange animal / green plant) instead of the generic
                    // carbs / emerald accents — distinguishable under protan/deutan/tritan
                    // vision and re-tuned per theme.
                    if (animalFrac > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(animalFrac)
                                .height(6.dp)
                                .background(c.sourceAnimal)
                        )
                    }
                    if (plantFrac > 0.01f) {
                        Box(
                            modifier = Modifier
                                .weight(plantFrac)
                                .height(6.dp)
                                .background(c.sourcePlant)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ProteinSourceMiniRow(
                        icon = Icons.Rounded.Egg,
                        tint = c.sourceAnimal,
                        label = "Animal",
                        grams = profile.animalProteinG,
                        modifier = Modifier.weight(1f)
                    )
                    ProteinSourceMiniRow(
                        icon = Icons.Rounded.Eco,
                        tint = c.sourcePlant,
                        label = "Plant",
                        grams = profile.plantProteinG,
                        modifier = Modifier.weight(1f)
                    )
                }

                AnimatedVisibility(visible = expanded) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Text(
                            text = "DIAAS ${"%.2f".format(profile.avgDiaas)} • PDCAAS ${"%.2f".format(profile.avgPdcaas)} • ${"%.1f".format(profile.totalLeucineG)} g leucine • ${profile.aminoCoveragePct}% amino data",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textMuted
                        )
                        ProteinCategory.entries.forEach { cat ->
                            val g = profile.byCategory[cat] ?: 0f
                            if (g > 0.1f) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        cat.displayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "${g.toInt()}g (${((g / total) * 100).toInt()}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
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
private fun ProteinSourceMiniRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    grams: Float,
    modifier: Modifier = Modifier
) {
    val c = TrackBratTokens.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(12.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${grams.toInt()} g",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun AminoRadarChart(
    scores: List<Float>,
    limitingIndex: Int,
    progress: Float,
    toneColor: Color,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val c = TrackBratTokens.colors
    val danger = c.dangerMuted
    // v1.2 fix: vertex + score label colors must follow the theme (were hardwired
    // near-white/near-black, unreadable in the light theme)
    val onSurface = MaterialTheme.colorScheme.onSurface
    val vertexCore = MaterialTheme.colorScheme.surfaceContainer

    Canvas(modifier = modifier) {
        val n = scores.size
        if (n < 3) return@Canvas
        // Radar spans 0 .. 1.5 of the WHO reference (100% ring at 2/3 radius) —
        // same scale GymMane uses; scores above 100% genuinely plot beyond the ring.
        val maxVal = 1.5f
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = (size.minDimension / 2f) - 26.dp.toPx()

        fun pointAt(i: Int, fraction: Float): Offset {
            val angle = -PI.toFloat() / 2f + (2f * PI.toFloat() * i / n)
            return Offset(
                center.x + cos(angle) * radius * fraction,
                center.y + sin(angle) * radius * fraction
            )
        }

        fun buildRing(fraction: Float): Path = Path().apply {
            val p0 = pointAt(0, fraction)
            moveTo(p0.x, p0.y)
            for (i in 1 until n) {
                val pi = pointAt(i, fraction)
                lineTo(pi.x, pi.y)
            }
            close()
        }

        val gridColor = c.cardBorder.copy(alpha = 0.8f)
        drawPath(buildRing(1f), color = gridColor, style = Stroke(width = 1.dp.toPx()))
        drawPath(buildRing(0.5f / maxVal), color = gridColor, style = Stroke(width = 1.dp.toPx()))
        for (i in 0 until n) {
            drawLine(gridColor, center, pointAt(i, 1f), strokeWidth = 1.dp.toPx())
        }
        // Highlighted 100% WHO reference target ring
        drawPath(
            buildRing(1f / maxVal),
            color = c.textMuted.copy(alpha = 0.85f),
            style = Stroke(width = 1.4.dp.toPx())
        )

        // Amino polygon — v1.2 fix: the fraction is score/1.5 with NO extra
        // clamp at 1.0 (the old clamp flattened every score above 100% to the
        // ring edge while the numeric label still said e.g. 150 — the chart
        // looked stuck/wrong). Only a 0.03 floor keeps empty axes visible.
        val poly = Path()
        for (i in 0 until n) {
            val frac = (scores[i] / maxVal).coerceIn(0.03f, 1f) * progress
            val p = pointAt(i, frac)
            if (i == 0) poly.moveTo(p.x, p.y) else poly.lineTo(p.x, p.y)
        }
        poly.close()

        drawPath(
            poly,
            brush = Brush.radialGradient(
                colors = listOf(toneColor.copy(alpha = 0.12f), toneColor.copy(alpha = 0.40f)),
                center = center,
                radius = radius.coerceAtLeast(1f)
            )
        )
        drawPath(
            poly,
            color = toneColor,
            style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
        )

        // Vertices + labels
        EssentialAminoAcid.entries.forEachIndexed { i, aa ->
            val low = i == limitingIndex && scores[i] < 1f
            val frac = (scores[i] / maxVal).coerceIn(0.03f, 1f) * progress
            val p = pointAt(i, frac)
            val dotR = if (low) 4.dp.toPx() else 2.8.dp.toPx()
            drawCircle(vertexCore, radius = dotR, center = p)
            drawCircle(
                if (low) danger else toneColor,
                radius = dotR,
                center = p,
                style = Stroke(width = 1.8.dp.toPx())
            )

            val labelPos = pointAt(i, 1f + 18.dp.toPx() / radius)
            val m1 = textMeasurer.measure(
                aa.shortLabel,
                style = TextStyle(
                    color = if (low) danger else c.textMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            val m2 = textMeasurer.measure(
                "${(scores[i] * 100f).roundToInt()}",
                style = TextStyle(
                    color = if (low) danger else onSurface,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            drawText(m1, topLeft = Offset(labelPos.x - m1.size.width / 2f, labelPos.y - m1.size.height))
            drawText(m2, topLeft = Offset(labelPos.x - m2.size.width / 2f, labelPos.y))
        }
    }
}
