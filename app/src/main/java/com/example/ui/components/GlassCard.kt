package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.TrackBratTokens

/**
 * v1.1: frosted-glass card — gradient-only implementation (no runtime RenderEffect
 * blur), so it stays perfectly smooth even on low-end devices:
 *  1. base surface color stays as-is (preserves existing contrast & readability)
 *  2. a faint vertical white sheen tint + top specular edge simulate glass
 *  3. an optional soft emerald ambient glow sits BEHIND the card for ambiance
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    ambientGlow: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val c = TrackBratTokens.colors
    val shape = RoundedCornerShape(26.dp)

    Box(modifier = modifier.fillMaxWidth()) {
        if (ambientGlow) {
            // soft aura peeking out behind the card's top-left corner
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = (-14).dp, top = (-14).dp)
                    .size(190.dp)
                    .clip(RoundedCornerShape(40.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(c.ambientGlow, Color.Transparent)
                        )
                    )
            )
        }
        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, c.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // vertical glass sheen: brighter at top, fading to nothing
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
                // top specular edge highlight
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, c.glassHighlight, Color.Transparent)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(contentPadding),
                    content = content
                )
            }
        }
    }
}

/**
 * Lightweight modifier-level glass sheen for existing Surface-based cards that
 * shouldn't change structure: paints the vertical tint + top specular edge over
 * whatever it is applied to.
 */
@Composable
fun Modifier.frostedSheen(): Modifier {
    val c = TrackBratTokens.colors
    return this
        .background(
            Brush.verticalGradient(
                colors = listOf(c.glassTint, Color.Transparent),
                startY = 0f,
                endY = Float.POSITIVE_INFINITY
            )
        )
}
