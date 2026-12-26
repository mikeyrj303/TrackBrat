package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Remove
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * Signature GymMane-inspired animated flowing liquid tile.
 * Renders two layered phase-shifted sine waves, a glowing foam crest, and rising bubbles/micro-foam.
 */
@Composable
fun LiquidWaveTile(
    title: String,
    primaryValue: String,
    goalLabel: String,
    progress: Float,
    icon: ImageVector,
    waveColorTop: Color,
    waveColorBottom: Color,
    crestColor: Color,
    quickActionLabel: String,
    secondaryActionLabel: String?,
    onQuickAdd: () -> Unit,
    onSecondaryAdd: (() -> Unit)? = null,
    onUndo: () -> Unit,
    onCardClick: () -> Unit,
    canUndo: Boolean,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    val clampedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "liquid_level_$tagPrefix"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "wave_$tagPrefix")
    val phase1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase1_$tagPrefix"
    )
    val phase2 by infiniteTransition.animateFloat(
        initialValue = (PI).toFloat(),
        targetValue = (3f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase2_$tagPrefix"
    )
    val bubbleDrift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bubbles_$tagPrefix"
    )

    val cardBg = MaterialTheme.colorScheme.surfaceContainer
    val borderColor = waveColorTop.copy(alpha = if (clampedProgress >= 1f) 0.55f else 0.24f)

    Surface(
        modifier = modifier
            .height(216.dp)
            .clip(RoundedCornerShape(24.dp))
            .testTag("${tagPrefix}_wave_tile")
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Animated flowing liquid canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Keep a tiny visible wave floor at 0% so the tile always feels alive
                val visualFill = 0.08f + clampedProgress * 0.80f
                val baseY = h * (1f - visualFill)
                val amp1 = 8.dp.toPx()
                val amp2 = 5.5.dp.toPx()

                // Back translucent wave
                val backPath = Path().apply {
                    moveTo(0f, h)
                    var x = 0f
                    val step = 6f
                    while (x <= w + step) {
                        val norm = x / w
                        val y = baseY - 4.dp.toPx() +
                            sin((norm * 2.2f * PI + phase2).toDouble()).toFloat() * amp2
                        lineTo(x, y)
                        x += step
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = backPath,
                    color = waveColorTop.copy(alpha = 0.28f)
                )

                // Front primary flowing wave with depth gradient
                val frontPath = Path().apply {
                    moveTo(0f, h)
                    var x = 0f
                    val step = 6f
                    while (x <= w + step) {
                        val norm = x / w
                        val y = baseY + sin((norm * 2.0f * PI + phase1).toDouble()).toFloat() * amp1
                        lineTo(x, y)
                        x += step
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = frontPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(waveColorTop.copy(alpha = 0.72f), waveColorBottom.copy(alpha = 0.88f)),
                        startY = baseY - amp1,
                        endY = h
                    )
                )

                // Luminous crest highlight line
                val crestPath = Path().apply {
                    var x = 0f
                    val step = 6f
                    var started = false
                    while (x <= w + step) {
                        val norm = x / w
                        val y = baseY + sin((norm * 2.0f * PI + phase1).toDouble()).toFloat() * amp1
                        if (!started) {
                            moveTo(x, y)
                            started = true
                        } else {
                            lineTo(x, y)
                        }
                        x += step
                    }
                }
                drawPath(
                    path = crestPath,
                    color = crestColor.copy(alpha = 0.85f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                )

                // Subtle rising bubbles / shake particles
                val seeds = listOf(0.18f, 0.36f, 0.52f, 0.71f, 0.84f)
                val radii = listOf(3.2f, 2.2f, 4.0f, 2.6f, 1.8f)
                seeds.forEachIndexed { idx, xFrac ->
                    val offsetCycle = (bubbleDrift + idx * 0.21f) % 1f
                    val bY = h - offsetCycle * (h - baseY - 6.dp.toPx()).coerceAtLeast(10f)
                    if (bY > baseY + 6.dp.toPx()) {
                        val wobble = sin((offsetCycle * 4f * PI + idx).toDouble()).toFloat() * 5.dp.toPx()
                        drawCircle(
                            color = Color.White.copy(alpha = (1f - offsetCycle) * 0.42f),
                            radius = radii[idx].dp.toPx(),
                            center = Offset(w * xFrac + wobble, bY)
                        )
                    }
                }
            }

            // Content overlay
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.28f),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = title,
                                    tint = crestColor,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }

                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }

                Column {
                    Text(
                        text = primaryValue,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = goalLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.80f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Primary quick add button
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.34f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .testTag("${tagPrefix}_quick_add")
                                .clickable(onClick = onQuickAdd)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add $title",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = quickActionLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }

                        if (secondaryActionLabel != null && onSecondaryAdd != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Black.copy(alpha = 0.30f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .testTag("${tagPrefix}_secondary_add")
                                    .clickable(onClick = onSecondaryAdd)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = secondaryActionLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        } else if (canUndo) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.30f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .testTag("${tagPrefix}_undo")
                                    .clickable(onClick = onUndo)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = "Undo last $title entry",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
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
