package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.TrackBratTokens

/**
 * v1.2 "foggy stained glass" dialog surface.
 *
 * The old dialogs were flat Material surfaces that looked like system alerts.
 * This one layers, from back to front:
 *   1. a deep tinted backdrop panel (the "glass" itself)
 *   2. diagonal colour banding (the "stained glass" lead strips:
 *      water/protein/emerald accents at very low alpha)
 *   3. a soft fog wash (faint sheen fading down, like frosted glass)
 *   4. a polished specular hairline on the top edge
 *   5. the title + content on top with normal theme contrast
 *
 * All layers are simple gradients (no runtime blur) so it stays smooth on
 * older devices, and every content color keeps using the Material scheme so
 * text always reads well regardless of theme.
 */
@Composable
fun StainedGlassDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val c = TrackBratTokens.colors
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, c.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // stained-glass lead strips: diagonal accent wash
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        c.water.copy(alpha = 0.13f),
                                        Color.Transparent,
                                        c.protein.copy(alpha = 0.11f),
                                        Color.Transparent,
                                        c.emerald.copy(alpha = 0.11f)
                                    )
                                )
                            )
                    )
                    // fog wash — frosted sheen fading downward
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(c.glassTint, Color.Transparent)
                                )
                            )
                    )
                    // polished specular top edge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        c.glassHighlight,
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.2.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        androidx.compose.foundation.layout.Spacer(
                            modifier = Modifier.height(14.dp)
                        )
                        content()
                    }
                }
            }
        }
    }
}

/**
 * v1.2 frosted-glass action button used inside glass dialogs — translucent
 * container with a crisp border, readable label in both light and dark themes.
 */
@Composable
fun GlassActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false
) {
    val c = TrackBratTokens.colors
    val container = if (filled) c.ctaBackground else c.glassTint
    val labelColor = if (filled) c.ctaContent else MaterialTheme.colorScheme.onSurface
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = container,
        border = BorderStroke(1.dp, if (filled) Color.Transparent else c.cardBorder),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(c.glassTint, Color.Transparent)
                    )
                )
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = labelColor
            )
        }
    }
}
