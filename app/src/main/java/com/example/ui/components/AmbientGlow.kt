package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * v1.2 ambient backlight — a soft halo that sits BEHIND a hero tile so the
 * vessel looks back-lit ("shuttle blue" for the water bottle, warm orange for
 * the shaker). Drawn behind the card body, never on top of text, so contrast
 * and readability are untouched.
 */
@Composable
fun AmbientGlow(
    glowColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        // wide aura behind the whole tile, clipped inside the parent so
        // neighbouring list items never get tinted
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(240.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            glowColor.copy(alpha = 0.20f),
                            glowColor.copy(alpha = 0.0f)
                        )
                    )
                )
        )
        content()
    }
}
