package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Signature GymMane 3D recessed circular plate dial used in the active Meal card.
 */
@Composable
fun RecessedPlateDial(
    progress: Float,
    accentColor: Color,
    isEmpty: Boolean,
    centerValue: String = "",
    modifier: Modifier = Modifier.size(112.dp)
) {
    // v1.2.1: recessed ceramic tones now follow the theme — in light themes the old
    // hard-coded graphite hexes rendered as glare-black discs on white cards.
    val recessedA = MaterialTheme.colorScheme.surfaceDim
    val recessedB = MaterialTheme.colorScheme.surfaceContainerHigh
    val recessedC = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Outer matte ceramic bevel rim (no filling arc per GymMane visual)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(recessedC, recessedA, recessedB),
                    center = center,
                    radius = r
                ),
                radius = r
            )
            // Soft inner recessed well shadow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(recessedB, recessedC),
                    center = Offset(center.x, center.y - r * 0.08f),
                    radius = r * 0.72f
                ),
                radius = r * 0.68f
            )
            // Subtle rim hairline highlight
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = r * 0.94f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }
        if (isEmpty) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Log meal",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp)
            )
        } else if (centerValue.isNotEmpty()) {
            Text(
                text = centerValue,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

/**
 * Recessed mini ring dial for GymMane's "IN DETAIL" cards (Sugar / Sodium).
 */
@Composable
fun DetailRingDial(
    progress: Float,
    accentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier.size(56.dp),
    overColor: Color = Color(0xFFD96A62)
) {
    val raw = progress.coerceAtLeast(0f)
    val isOver = raw > 1.0f
    val activeColor = if (isOver) overColor else accentColor
    val sweep by animateFloatAsState(
        targetValue = raw.coerceIn(0f, 1f),
        animationSpec = tween(750, easing = FastOutSlowInEasing),
        label = "detail_ring"
    )
    // v1.2.1: track + recessed fill follow the theme (was hard-coded graphite,
    // near-black on white cards in Daylight)
    val trackColor = MaterialTheme.colorScheme.surfaceDim
    val recessedFill = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 6.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)

            // Recessed subtle matte fill behind icon
            drawCircle(
                color = recessedFill,
                radius = (size.minDimension / 2f) - stroke
            )
            // Full background ring track
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke)
            )
            if (sweep > 0.005f) {
                val baseColor = Color(
                    red = activeColor.red * 0.65f + trackColor.red * 0.35f,
                    green = activeColor.green * 0.65f + trackColor.green * 0.35f,
                    blue = activeColor.blue * 0.65f + trackColor.blue * 0.35f,
                    alpha = 1f
                )
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(baseColor, activeColor),
                        start = Offset(0f, size.height),
                        end = Offset(size.width, 0f)
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep * 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = activeColor,
            modifier = Modifier.size(17.dp)
        )
    }
}


/**
 * Exact replica of GymMane's "THIS WEEK" and "BODYWEIGHT" area line chart.
 */
@Composable
fun GymManeAreaChart(
    values: List<Float>,
    labels: List<String>,
    lineColor: Color,
    targetLine: Float? = null,
    targetLabel: String? = null,
    highlightLastPill: Boolean = false,
    formatValue: (Float) -> String = { it.toInt().toString() },
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(146.dp)
) {
    val textMeasurer = rememberTextMeasurer()
    val nonZeroIndices = values.indices.filter { values[it] > 0f }
    // v1.2.1 fix: chart text + rule colors follow the theme. The old hard-coded
    // white/near-white labels were literally white-on-white on the Daylight card.
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val highlightColor = MaterialTheme.colorScheme.onBackground
    val ruleColor = MaterialTheme.colorScheme.outline
    val pillColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val markerCore = MaterialTheme.colorScheme.surface

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (values.isEmpty()) return@Canvas
            val w = size.width
            val h = size.height
            val padTop = 26.dp.toPx()
            val padBot = 8.dp.toPx()
            val chartH = (h - padTop - padBot).coerceAtLeast(20f)
            val rightReserve = if (targetLabel != null) 44.dp.toPx() else 12.dp.toPx()
            val plotW = (w - rightReserve).coerceAtLeast(40f)
            val slot = if (values.size > 1) plotW / (values.size - 1) else plotW

            val validVals = nonZeroIndices.map { values[it] }
            val rawMin = minOf(validVals.minOrNull() ?: 0f, targetLine ?: Float.MAX_VALUE)
            val rawMax = maxOf(validVals.maxOrNull() ?: 1f, targetLine ?: Float.MIN_VALUE)
            val spread = (rawMax - rawMin).coerceAtLeast(if (rawMax > 100f) 400f else 1.5f)
            val lo = rawMin - spread * 0.22f
            val hi = rawMax + spread * 0.18f
            val span = (hi - lo).coerceAtLeast(1f)

            fun yFor(v: Float): Float = padTop + chartH - ((v - lo) / span) * chartH
            fun xFor(idx: Int): Float = if (values.size == 1) plotW / 2f else idx * slot + 8.dp.toPx()

            // Optional horizontal dashed target line
            if (targetLine != null) {
                val ty = yFor(targetLine)
                drawLine(
                    color = ruleColor,
                    start = Offset(0f, ty),
                    end = Offset(plotW + 8.dp.toPx(), ty),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )
                if (targetLabel != null) {
                    val m = textMeasurer.measure(
                        targetLabel,
                        style = TextStyle(color = labelColor, fontSize = 10.sp)
                    )
                    drawText(m, topLeft = Offset(w - m.size.width, ty - m.size.height / 2f))
                }
            }

            // Bottom hairline baseline
            drawLine(
                color = ruleColor,
                start = Offset(0f, h - 1.dp.toPx()),
                end = Offset(w, h - 1.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )

            if (nonZeroIndices.isNotEmpty()) {
                val pts = nonZeroIndices.map { i -> i to Offset(xFor(i), yFor(values[i])) }

                if (pts.size >= 2) {
                    val fillPath = Path().apply {
                        moveTo(pts.first().second.x, h - 1.dp.toPx())
                        pts.forEach { lineTo(it.second.x, it.second.y) }
                        lineTo(pts.last().second.x, h - 1.dp.toPx())
                        close()
                    }
                    drawPath(
                        fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.24f), Color.Transparent),
                            startY = pts.minOf { it.second.y },
                            endY = h
                        )
                    )

                    val strokePath = Path().apply {
                        moveTo(pts.first().second.x, pts.first().second.y)
                        pts.drop(1).forEach { lineTo(it.second.x, it.second.y) }
                    }
                    drawPath(
                        strokePath,
                        color = lineColor,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Draw hollow circle markers + numeric labels above points
                pts.forEachIndexed { idx, (_, c) ->
                    val isLast = idx == pts.lastIndex
                    val valText = formatValue(values[pts[idx].first])
                    val m = textMeasurer.measure(
                        valText,
                        style = TextStyle(
                            color = if (isLast && highlightLastPill) highlightColor else labelColor,
                            fontSize = 10.sp,
                            fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium
                        )
                    )
                    val tx = (c.x - m.size.width / 2f).coerceIn(0f, w - m.size.width)
                    val ty = (c.y - m.size.height - 8.dp.toPx()).coerceAtLeast(0f)

                    if (isLast && highlightLastPill) {
                        drawRoundRect(
                            color = pillColor,
                            topLeft = Offset(tx - 6.dp.toPx(), ty - 2.dp.toPx()),
                            size = Size(m.size.width + 12.dp.toPx(), m.size.height + 4.dp.toPx()),
                            cornerRadius = CornerRadius(99f, 99f)
                        )
                    }
                    drawText(m, topLeft = Offset(tx, ty))

                    drawCircle(
                        color = markerCore,
                        radius = if (isLast && highlightLastPill) 5.5.dp.toPx() else 4.2.dp.toPx(),
                        center = c
                    )
                    drawCircle(
                        color = lineColor,
                        radius = if (isLast && highlightLastPill) 5.5.dp.toPx() else 4.2.dp.toPx(),
                        center = c,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = if (targetLabel != null) 44.dp else 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEachIndexed { idx, lbl ->
                val active = idx == labels.lastIndex
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (active) MaterialTheme.colorScheme.onBackground else labelColor
                )
            }
        }
    }
}
