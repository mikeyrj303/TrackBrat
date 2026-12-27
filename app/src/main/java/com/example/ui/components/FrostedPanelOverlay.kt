package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * v1.2.1 frosted-glass overlay for the water & protein vessel panels.
 *
 * Painted INSIDE the clipped card Surface (so it never escapes the rounded
 * corners) directly above the base surface colour and BELOW the content:
 *  1. a drink-coloured translucent haze rising from the bottom (blue for the
 *     water bottle, the theme's protein hue for the shaker) — the "little glow
 *     from background" — faint enough that text contrast is untouched;
 *  2. a faint accent tint at the very top + a specular top edge line, the
 *     classic frosted-glass sheen (gradient-only, no runtime blur cost).
 *
 * The accent colour comes from the active theme palette, so switching themes
 * recolours both the haze and the sheen together with the liquid inside.
 */
@Composable
fun FrostedPanelOverlay(
    accent: Color,
    hazeAlpha: Float = 0.16f,
    // Pass Modifier.matchParentSize() from inside the wrapping BoxScope so the
    // overlay exactly covers the card without contributing to its measured size
    // (same pattern as the hero card's glass sheen layers).
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        // bottom-up drink-tinted haze
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            accent.copy(alpha = hazeAlpha * 0.35f),
                            accent.copy(alpha = hazeAlpha)
                        ),
                        startY = 0f,
                        endY = Float.POSITIVE_INFINITY
                    )
                )
        )
        // faint accent tint across the top
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = Float.POSITIVE_INFINITY
                    )
                )
        )
        // specular top-edge highlight line
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(2.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.28f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}
