package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class TrackBratExtendedColors(
    val water: Color,
    val waterDeep: Color,
    val waterContainer: Color,
    val protein: Color,
    val proteinDeep: Color,
    val proteinContainer: Color,
    val carbs: Color,
    val carbsContainer: Color,
    val fat: Color,
    val fatContainer: Color,
    val calories: Color,
    val caloriesContainer: Color,
    val emerald: Color,        // Semantic "positive / done / accent" mapped to GymMane muted sage!
    val emeraldDeep: Color,
    val emeraldContainer: Color,
    val weightBlue: Color,
    val cardBorder: Color,
    val cardBorderSubtle: Color,
    val cardElevated: Color,
    val ctaBackground: Color,
    val ctaContent: Color,
    val textMuted: Color,
    // v1.1: muted danger color for destructive menu items
    val dangerMuted: Color,
    // v1.1 frosted-glass tokens (gradient-only, GPU-cheap, no runtime blur)
    val glassTint: Color,          // translucent overlay color for glass surfaces
    val glassHighlight: Color,     // top-edge specular highlight
    val ambientGlow: Color         // soft emerald aura behind hero cards
)

private val DarkExtendedColors = TrackBratExtendedColors(
    water = GymWaterBlue,
    waterDeep = GymWaterDeep,
    waterContainer = GymWaterContainer,
    protein = GymProteinCopper,
    proteinDeep = GymProteinDeep,
    proteinContainer = GymProteinContainer,
    carbs = GymCarbsSand,
    carbsContainer = GymCarbsContainer,
    fat = GymFatBronze,
    fatContainer = GymFatContainer,
    calories = GymBurnAmber,
    caloriesContainer = GymBurnContainer,
    emerald = GymSageDone,
    emeraldDeep = GymSageBorder,
    emeraldContainer = GymSageContainer,
    weightBlue = GymWeightSlateBlue,
    cardBorder = GymBorder,
    cardBorderSubtle = GymBorderSubtle,
    cardElevated = GymCardElevated,
    ctaBackground = GymWhiteCta,
    ctaContent = GymWhiteCtaText,
    textMuted = GymTextTertiary,
    glassTint = Color(0x14FFFFFF),        // ~8% white sheen over dark surfaces
    glassHighlight = Color(0x1FFFFFFF),    // top specular edge
    ambientGlow = Color(0x2E93AE76),       // sage aura at ~18% alpha
    dangerMuted = GymDangerMuted
)

private val LightExtendedColors = TrackBratExtendedColors(
    water = LightWaterBlue,
    waterDeep = Color(0xFF1D547D),
    waterContainer = Color(0xFFE6F1F8),
    protein = LightProteinCopper,
    proteinDeep = Color(0xFF834721),
    proteinContainer = Color(0xFFF6ECE6),
    carbs = Color(0xFFA27B38),
    carbsContainer = Color(0xFFF7F2E6),
    fat = Color(0xFF806658),
    fatContainer = Color(0xFFF2ECE9),
    calories = Color(0xFFAD693B),
    caloriesContainer = Color(0xFFF6EDE6),
    emerald = LightSageDone,
    emeraldDeep = Color(0xFF455E30),
    emeraldContainer = Color(0xFFEBF1E5),
    weightBlue = LightWaterBlue,
    cardBorder = LightOutline,
    cardBorderSubtle = Color(0xFFE5E5E8),
    cardElevated = LightCardElevated,
    ctaBackground = Color(0xFF141416),
    ctaContent = Color(0xFFF5F5F6),
    textMuted = Color(0xFF7B7B84),
    glassTint = Color(0x0F141416),        // subtle dark glass on light surfaces
    glassHighlight = Color(0x66FFFFFF),    // brighter specular on light theme
    ambientGlow = Color(0x2493AE76),
    dangerMuted = Color(0xFFB3474A)
)

val LocalTrackBratColors = staticCompositionLocalOf { DarkExtendedColors }

private val TrackBratDarkScheme = darkColorScheme(
    primary = GymWhiteCta,
    onPrimary = GymWhiteCtaText,
    primaryContainer = GymCardElevated,
    onPrimaryContainer = GymTextPrimary,
    secondary = GymWaterBlue,
    onSecondary = Color(0xFF0A141C),
    secondaryContainer = GymWaterContainer,
    onSecondaryContainer = GymWaterBlue,
    tertiary = GymProteinCopper,
    onTertiary = Color(0xFF1E120A),
    tertiaryContainer = GymProteinContainer,
    onTertiaryContainer = GymProteinCopper,
    background = GymBg,
    onBackground = GymTextPrimary,
    surface = GymSurface,
    onSurface = GymTextPrimary,
    surfaceVariant = GymCard,
    onSurfaceVariant = GymTextSecondary,
    surfaceContainerLowest = GymBg,
    surfaceContainerLow = GymSurface,
    surfaceContainer = GymCard,
    surfaceContainerHigh = GymCardElevated,
    surfaceContainerHighest = Color(0xFF28282C),
    outline = GymBorder,
    outlineVariant = GymBorderSubtle,
    error = GymDangerMuted,
    onError = Color(0xFF230C0E)
)

private val TrackBratLightScheme = lightColorScheme(
    primary = Color(0xFF141416),
    onPrimary = Color.White,
    primaryContainer = LightCardElevated,
    onPrimaryContainer = LightTextPrimary,
    secondary = LightWaterBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6F1F8),
    onSecondaryContainer = Color(0xFF153D59),
    tertiary = LightProteinCopper,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF6ECE6),
    onTertiaryContainer = Color(0xFF633519),
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightCardElevated,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBg,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightCardElevated,
    surfaceContainerHighest = Color(0xFFE2E2E6),
    outline = LightOutline,
    outlineVariant = Color(0xFFE6E6EA),
    error = Color(0xFFB3474A),
    onError = Color.White
)

val TrackBratShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TrackBratTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TrackBratDarkScheme else TrackBratLightScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalTrackBratColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TrackBratTypography,
            shapes = TrackBratShapes,
            content = content
        )
    }
}

object TrackBratTokens {
    val colors: TrackBratExtendedColors
        @Composable get() = LocalTrackBratColors.current
}
