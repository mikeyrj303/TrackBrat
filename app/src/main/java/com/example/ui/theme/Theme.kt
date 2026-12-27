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
    val emerald: Color,        // Semantic "positive / done / accent"
    val emeraldDeep: Color,
    val emeraldContainer: Color,
    val weightBlue: Color,
    val cardBorder: Color,
    val cardBorderSubtle: Color,
    val cardElevated: Color,
    val ctaBackground: Color,
    val ctaContent: Color,
    val textMuted: Color,
    // muted danger color for destructive menu items
    val dangerMuted: Color,
    // frosted-glass tokens (gradient-only, GPU-cheap, no runtime blur)
    val glassTint: Color,          // translucent overlay color for glass surfaces
    val glassHighlight: Color,     // top-edge specular highlight
    val ambientGlow: Color,        // soft aura behind hero cards
    // v1.2.1: colour-blind-safe source accents for the vitamins & protein-quality
    // cards. Okabe-Ito derived hues (green / orange / blue) that stay mutually
    // distinguishable under protan/deutan/tritan vision AND re-tune per theme so
    // switching themes recolours plant / animal / supplement contributions.
    val sourcePlant: Color,
    val sourceAnimal: Color,
    val sourceSupplement: Color
)

private val DarkExtendedColors = ThemePalettes.matte
private val LightExtendedColors = ThemePalettes.light

val LocalTrackBratColors = staticCompositionLocalOf { DarkExtendedColors }

// ---------------------------------------------------------------------------
// Material schemes per theme. Every on* color is paired against its container
// brightness so text stays readable in all 10 themes.
// ---------------------------------------------------------------------------

private fun darkScheme(
    bg: Color, surface: Color, card: Color, elevated: Color,
    text: Color, textSecondary: Color, border: Color, borderSubtle: Color,
    accent: Color, onAccent: Color, extended: TrackBratExtendedColors
) = darkColorScheme(
    primary = extended.ctaBackground,
    onPrimary = extended.ctaContent,
    primaryContainer = elevated,
    onPrimaryContainer = text,
    secondary = extended.water,
    // v1.2.1 fix: the old branch was dead (both arms identical); measured pairs:
    // dark navy on a bright water accent = 7-11:1, white = 1.6-2.4:1. Dark text
    // wins for every dark theme's water accent.
    onSecondary = Color(0xFF06131A),
    secondaryContainer = extended.waterContainer,
    onSecondaryContainer = extended.water,
    tertiary = extended.protein,
    onTertiary = Color(0xFF1E120A),
    tertiaryContainer = extended.proteinContainer,
    onTertiaryContainer = extended.protein,
    background = bg,
    onBackground = text,
    surface = surface,
    onSurface = text,
    surfaceVariant = card,
    onSurfaceVariant = textSecondary,
    surfaceContainerLowest = bg,
    surfaceContainerLow = surface,
    surfaceContainer = card,
    surfaceContainerHigh = elevated,
    surfaceContainerHighest = elevated.copy(alpha = 1f),
    outline = border,
    outlineVariant = borderSubtle,
    error = extended.dangerMuted,
    onError = Color(0xFF230C0E),
    // v1.2.1: recessed track / plate / dial fills that used to be hard-coded
    // graphite hexes (invisible-on-white or glare-black in the Daylight theme).
    // Dark schemes keep the recessed graphite look; the LIGHT scheme maps them
    // to soft neutral grays so "still dark elements" turn muted on white.
    surfaceDim = card
)

private fun lightScheme(
    bg: Color, surface: Color, elevated: Color,
    text: Color, textSecondary: Color, border: Color, borderSubtle: Color,
    extended: TrackBratExtendedColors
) = lightColorScheme(
    primary = extended.ctaBackground,
    onPrimary = extended.ctaContent,
    primaryContainer = elevated,
    onPrimaryContainer = text,
    secondary = extended.water,
    // v1.2.1 fix: white on the mid-tone water/protein blues & coppers measured
    // 2.7-3.5:1 in the Daylight theme — dark navy text wins on every water accent
    // (3.95:1 vs 4.30:1 — near-tie; navy pairs with the waterDeep containers).
    onSecondary = Color(0xFF06131A),
    secondaryContainer = extended.waterContainer,
    onSecondaryContainer = extended.waterDeep,
    tertiary = extended.protein,
    onTertiary = extended.proteinDeep,
    tertiaryContainer = extended.proteinContainer,
    onTertiaryContainer = extended.proteinDeep,
    background = bg,
    onBackground = text,
    surface = surface,
    onSurface = text,
    surfaceVariant = elevated,
    onSurfaceVariant = textSecondary,
    surfaceContainerLowest = surface,
    surfaceContainerLow = bg,
    surfaceContainer = surface,
    surfaceContainerHigh = elevated,
    surfaceContainerHighest = borderSubtle,
    outline = border,
    outlineVariant = borderSubtle,
    error = extended.dangerMuted,
    onError = Color(0xFF2B0E10),
    // v1.2.1: soft neutral gray for recessed track/plate/dial fills in light
    // themes — the old hard-coded graphite hexes read as glare-black on white.
    surfaceDim = Color(0xFFE4E4E7),
    surfaceBright = surface
)

// --- Backgrounds per dark theme (bg / surface / card / elevated) ---
private fun schemeFor(theme: AppTheme, custom: CustomThemeColors?): androidx.compose.material3.ColorScheme {
    return when (theme) {
        AppTheme.MATTE -> darkScheme(
            GymBg, GymSurface, GymCard, GymCardElevated,
            GymTextPrimary, GymTextSecondary, GymBorder, GymBorderSubtle,
            GymWaterBlue, Color(0xFF0A141C), ThemePalettes.matte
        )
        AppTheme.NEON -> darkScheme(
            Color(0xFF0A0E18), Color(0xFF101527), Color(0xFF141B31), Color(0xFF1E2842),
            Color(0xFFE4EBFA), Color(0xFF7D92B5), Color(0xFF31415E), Color(0xFF26324B),
            ThemePalettes.neon.water, Color(0xFF06131A), ThemePalettes.neon
        )
        AppTheme.BLOSSOM -> darkScheme(
            Color(0xFF15100F), Color(0xFF1B1519), Color(0xFF231B21), Color(0xFF2E222C),
            Color(0xFFF5E9F0), Color(0xFFA08D9C), Color(0xFF443241), Color(0xFF362934),
            ThemePalettes.blossom.water, Color(0xFF16101A), ThemePalettes.blossom
        )
        AppTheme.OCEAN -> darkScheme(
            Color(0xFF0A1116), Color(0xFF0F1A21), Color(0xFF14212B), Color(0xFF1C2A36),
            Color(0xFFE3EDF4), Color(0xFF7492A8), Color(0xFF2A3B4A), Color(0xFF22303C),
            ThemePalettes.ocean.water, Color(0xFF08131B), ThemePalettes.ocean
        )
        AppTheme.FOREST -> darkScheme(
            Color(0xFF0F1209), Color(0xFF141810), Color(0xFF1A2016), Color(0xFF212A1F),
            Color(0xFFEAF0E0), Color(0xFF83957C), Color(0xFF2F3A2C), Color(0xFF262F23),
            ThemePalettes.forest.water, Color(0xFF0D1410), ThemePalettes.forest
        )
        AppTheme.CB_PROTAN -> darkScheme(
            Color(0xFF0C0C0D), Color(0xFF121213), Color(0xFF171718), Color(0xFF1E1E23),
            Color(0xFFF4F4F5), Color(0xFF8A8A92), Color(0xFF2E2E33), Color(0xFF25252A),
            ThemePalettes.cbProtan.water, Color(0xFF0A1216), ThemePalettes.cbProtan
        )
        AppTheme.CB_DEUTAN -> darkScheme(
            Color(0xFF0C0C0D), Color(0xFF121213), Color(0xFF171718), Color(0xFF1E1E23),
            Color(0xFFF4F4F5), Color(0xFF8A8A92), Color(0xFF2E2E33), Color(0xFF25252A),
            ThemePalettes.cbDeutan.water, Color(0xFF06141A), ThemePalettes.cbDeutan
        )
        AppTheme.CB_TRITAN -> darkScheme(
            Color(0xFF0C0C0D), Color(0xFF121213), Color(0xFF171718), Color(0xFF1E1E23),
            Color(0xFFF4F4F5), Color(0xFF8A8A92), Color(0xFF2E2E33), Color(0xFF25252A),
            ThemePalettes.cbTritan.water, Color(0xFF06141A), ThemePalettes.cbTritan
        )
        AppTheme.LIGHT -> lightScheme(
            Color(0xFFF5F5F6), Color(0xFFFFFFFF), Color(0xFFECECEE),
            Color(0xFF121214), Color(0xFF5A5A62),
            Color(0xFFD9D9DE), Color(0xFFE6E6EA), ThemePalettes.light
        )
        AppTheme.CUSTOM -> {
            val cc = sanitizedCustom(custom)
            darkScheme(
                Color(0xFF0C0C0D), Color(0xFF121213), Color(0xFF171718), Color(0xFF202022),
                Color(0xFFF4F4F5), Color(0xFF9E9EA4), Color(0xFF29292C), Color(0xFF212124),
                cc.water, Color(0xFF0A141C), cc
            )
        }
    }
}

/** Extended tokens for CUSTOM theme derived from the user's RGB hex. */
fun sanitizedCustom(custom: CustomThemeColors?): TrackBratExtendedColors {
    if (custom == null) return ThemePalettes.matte
    return TrackBratExtendedColors(
        water = custom.accent, waterDeep = custom.accent.copy(alpha = 1f).darken(0.45f),
        waterContainer = Color(0xFF17222B),
        protein = custom.accent2, proteinDeep = custom.accent2.darken(0.45f), proteinContainer = Color(0xFF261D18),
        carbs = Color(0xFFC9A66B), carbsContainer = Color(0xFF262016),
        fat = Color(0xFFA88C7D), fatContainer = Color(0xFF231D1A),
        calories = Color(0xFFC98B5E), caloriesContainer = Color(0xFF261D16),
        emerald = custom.accent3, emeraldDeep = custom.accent3.darken(0.4f), emeraldContainer = Color(0xFF1D2318),
        weightBlue = Color(0xFF7FA9CA),
        cardBorder = Color(0xFF29292C), cardBorderSubtle = Color(0xFF212124), cardElevated = Color(0xFF202022),
        ctaBackground = Color(0xFFF3F3F4), ctaContent = Color(0xFF111112), textMuted = Color(0xFF73737A),
        glassTint = custom.accent.copy(alpha = 0.10f), glassHighlight = Color(0x1FFFFFFF),
        ambientGlow = custom.accent.copy(alpha = 0.18f), dangerMuted = Color(0xFFD16D70),
        // v1.2.1: CB-safe source trio for CUSTOM — anchors come from the user's
        // accents when they hold enough contrast, else fall back to Okabe-Ito.
        sourcePlant = withEnoughContrast(custom.accent3, Color(0xFF7FA96B)),
        sourceAnimal = withEnoughContrast(custom.accent2, Color(0xFFE5A558)),
        sourceSupplement = withEnoughContrast(custom.accent, Color(0xFF56B4E9))
    )
}

/** v1.2.1 helper: use the user's accent if it is mid-tone enough to read as a
 *  distinguishable source colour; otherwise fall back to an Okabe-Ito hue. */
private fun withEnoughContrast(candidate: Color, fallback: Color): Color =
    if (candidate.luminance() > 0.04f && candidate.luminance() < 0.78f) candidate else fallback

private fun Color.darken(f: Float): Color =
    Color(red * (1f - f), green * (1f - f), blue * (1f - f), alpha)

private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/** User-editable custom theme values (RGB) stored in prefs. */
@Immutable
data class CustomThemeColors(
    val accent: Color = GymWaterBlue,
    val accent2: Color = GymProteinCopper,
    val accent3: Color = GymSageDone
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
    appTheme: AppTheme = AppTheme.MATTE,
    customColors: CustomThemeColors? = null,
    content: @Composable () -> Unit
) {
    val colorScheme = schemeFor(appTheme, customColors)
    val extendedColors = when (appTheme) {
        AppTheme.MATTE -> ThemePalettes.matte
        AppTheme.LIGHT -> ThemePalettes.light
        AppTheme.NEON -> ThemePalettes.neon
        AppTheme.BLOSSOM -> ThemePalettes.blossom
        AppTheme.OCEAN -> ThemePalettes.ocean
        AppTheme.FOREST -> ThemePalettes.forest
        AppTheme.CB_PROTAN -> ThemePalettes.cbProtan
        AppTheme.CB_DEUTAN -> ThemePalettes.cbDeutan
        AppTheme.CB_TRITAN -> ThemePalettes.cbTritan
        AppTheme.CUSTOM -> sanitizedCustom(customColors)
    }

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

/** Legacy helper kept for old call sites: dark boolean now maps to presets. */
@Composable
fun TrackBratTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    TrackBratTheme(appTheme = if (darkTheme) AppTheme.MATTE else AppTheme.LIGHT, content = content)
}
