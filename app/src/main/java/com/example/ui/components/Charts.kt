package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun CalorieArcGauge(
    consumed: Float,
    goal: Float,
    primaryColor: Color,
    overColor: Color,
    trackColor: Color,
    centerTitle: String,
    centerSubtitle: String,
    modifier: Modifier = Modifier.size(168.dp)
) {
    val safeGoal = goal.coerceAtLeast(1f)
    val rawRatio = consumed / safeGoal
    val animatedSweep by animateFloatAsState(
        targetValue = rawRatio.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "kcal_arc"
    )
    val isOver = rawRatio > 1.02f

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 14.dp.toPx()
            val inset = strokeWidth / 2f + 2.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val startAngle = 140f
            val totalSweep = 260f

            // Track
            drawArc(
                color = trackColor,
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Active progress arc
            val activeSweep = (totalSweep * animatedSweep).coerceAtLeast(0f)
            if (activeSweep > 1f) {
                drawArc(
                    brush = if (isOver) {
                        Brush.sweepGradient(listOf(overColor, overColor.copy(alpha = 0.85f)))
                    } else {
                        Brush.sweepGradient(
                            listOf(primaryColor.copy(alpha = 0.7f), primaryColor)
                        )
                    },
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTitle,
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isOver) overColor else MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun BarTrendChart(
    values: List<Float>,
    goalLine: Float?,
    barColor: Color,
    secondaryValues: List<Float>? = null,
    secondaryColor: Color = Color.Transparent,
    trackColor: Color,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(150.dp)
) {
    // v1.2.1: goal-line rule + marker core follow the theme (were white / near-black)
    val goalRuleColor = MaterialTheme.colorScheme.outline
    val markerCore = MaterialTheme.colorScheme.surface
    val maxVal = maxOf(
        values.maxOrNull() ?: 0f,
        secondaryValues?.maxOrNull() ?: 0f,
        goalLine ?: 0f,
        1f
    ) * 1.12f

    Canvas(modifier = modifier) {
        if (values.isEmpty()) return@Canvas
        val w = size.width
        val h = size.height
        val count = values.size
        val slot = w / count
        val barWidth = (slot * 0.56f).coerceIn(6.dp.toPx(), 26.dp.toPx())

        values.forEachIndexed { i, v ->
            val cx = slot * i + slot / 2f
            // Subtle background slot bar
            drawRoundRect(
                color = trackColor.copy(alpha = 0.35f),
                topLeft = Offset(cx - barWidth / 2f, 0f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            val barH = ((v / maxVal) * h).coerceAtLeast(if (v > 0f) 4.dp.toPx() else 0f)
            if (barH > 0f) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(barColor, barColor.copy(alpha = 0.65f)),
                        startY = h - barH,
                        endY = h
                    ),
                    topLeft = Offset(cx - barWidth / 2f, h - barH),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
            if (secondaryValues != null && i < secondaryValues.size && secondaryValues[i] > 0f) {
                val secH = ((secondaryValues[i] / maxVal) * h).coerceAtLeast(3.dp.toPx())
                drawCircle(
                    color = secondaryColor,
                    radius = 3.5.dp.toPx(),
                    center = Offset(cx, h - secH)
                )
            }
        }

        if (goalLine != null && goalLine > 0f) {
            val gy = h - (goalLine / maxVal) * h
            drawLine(
                color = goalRuleColor,
                start = Offset(0f, gy),
                end = Offset(w, gy),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
        }
    }
}

@Composable
fun LineTrendChart(
    points: List<Float>,
    lineColor: Color,
    fillColor: Color,
    goalLine: Float? = null,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(145.dp)
) {
    // v1.2.1: goal-line rule + marker core follow the theme (were white / near-black)
    val goalRuleColor = MaterialTheme.colorScheme.outline
    val markerCore = MaterialTheme.colorScheme.surface
    Canvas(modifier = modifier) {
        if (points.isEmpty()) return@Canvas
        val minVal = minOf(points.minOrNull() ?: 0f, goalLine ?: Float.MAX_VALUE)
        val maxVal = maxOf(points.maxOrNull() ?: 1f, goalLine ?: Float.MIN_VALUE)
        val range = (maxVal - minVal).coerceAtLeast(1f)
        val pad = range * 0.15f
        val lo = minVal - pad
        val hi = maxVal + pad
        val span = (hi - lo).coerceAtLeast(1f)

        val w = size.width
        val h = size.height
        val coords = points.mapIndexed { idx, v ->
            val x = if (points.size == 1) w / 2f else (idx.toFloat() / (points.size - 1)) * w
            val y = h - ((v - lo) / span) * h
            Offset(x, y)
        }

        if (goalLine != null) {
            val gy = h - ((goalLine - lo) / span) * h
            drawLine(
                color = goalRuleColor,
                start = Offset(0f, gy),
                end = Offset(w, gy),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
        }

        if (coords.size >= 2) {
            val areaPath = Path().apply {
                moveTo(coords.first().x, h)
                coords.forEach { lineTo(it.x, it.y) }
                lineTo(coords.last().x, h)
                close()
            }
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(listOf(fillColor.copy(alpha = 0.32f), Color.Transparent))
            )

            val strokePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                coords.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(
                path = strokePath,
                color = lineColor,
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        coords.forEach { c ->
            drawCircle(color = lineColor, radius = 4.dp.toPx(), center = c)
            drawCircle(color = markerCore, radius = 1.8.dp.toPx(), center = c)
        }
    }
}

@Composable
fun MacroDonutChart(
    proteinG: Float,
    carbsG: Float,
    fatG: Float,
    proteinColor: Color,
    carbsColor: Color,
    fatColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier.size(132.dp)
) {
    val pKcal = proteinG * 4f
    val cKcal = carbsG * 4f
    val fKcal = fatG * 9f
    val total = (pKcal + cKcal + fKcal)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sw = 14.dp.toPx()
            val inset = sw / 2f + 2.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val tl = Offset(inset, inset)
            if (total <= 0.1f) {
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = tl,
                    size = arcSize,
                    style = Stroke(sw)
                )
                return@Canvas
            }
            val segments = listOf(
                pKcal / total * 360f to proteinColor,
                cKcal / total * 360f to carbsColor,
                fKcal / total * 360f to fatColor
            )
            var start = -90f
            segments.forEach { (sweep, col) ->
                if (sweep > 1f) {
                    drawArc(
                        color = col,
                        startAngle = start,
                        sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = tl,
                        size = arcSize,
                        style = Stroke(width = sw, cap = StrokeCap.Butt)
                    )
                    start += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (total > 0f) "${total.toInt()}" else "0",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "macro kcal",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
