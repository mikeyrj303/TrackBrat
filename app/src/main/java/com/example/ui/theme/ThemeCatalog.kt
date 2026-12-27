package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * v1.2 theme catalogue.
 *
 * Each preset re-tunes the WHOLE Material scheme plus the extended TrackBrat
 * tokens (water/protein/carbs/fat accents, glass tints, ambient glow) so
 * switching a theme changes everything at once and always keeps text
 * readable: onPrimary/onSurface pairs are flipped per brightness.
 *
 * Groups:
 *  - Core presets: MATTE (original), LIGHT, NEON, BLOSSOM, OCEAN, FOREST
 *  - Colour-blind-safe: PROTANOPIA, DEUTERANOPIA, TRITANOPIA
 *    (Okabe-Ito derived accents that avoid red/green confusion, high contrast text)
 *  - CUSTOM (RGB hex chosen in Settings, sanitized against the background)
 */
enum class AppTheme(val label: String, val cbSafe: Boolean) {
    MATTE("Matte Graphite", false),
    LIGHT("Daylight", false),
    NEON("Neon", false),
    BLOSSOM("Blossom 🌸", false),
    OCEAN("Ocean", false),
    FOREST("Forest", false),
    CB_PROTAN("Protan (colour-blind)", true),
    CB_DEUTAN("Deutan (colour-blind)", true),
    CB_TRITAN("Tritan (colour-blind)", true),
    CUSTOM("Custom", false)
}

object ThemePalettes {
    // ---------- MATTE (original GymMane graphite) ----------
    val matte = TrackBratExtendedColors(
        water = GymWaterBlue, waterDeep = GymWaterDeep, waterContainer = GymWaterContainer,
        protein = GymProteinCopper, proteinDeep = GymProteinDeep, proteinContainer = GymProteinContainer,
        carbs = GymCarbsSand, carbsContainer = GymCarbsContainer,
        fat = GymFatBronze, fatContainer = GymFatContainer,
        calories = GymBurnAmber, caloriesContainer = GymBurnContainer,
        emerald = GymSageDone, emeraldDeep = GymSageBorder, emeraldContainer = GymSageContainer,
        weightBlue = GymWeightSlateBlue,
        cardBorder = GymBorder, cardBorderSubtle = GymBorderSubtle, cardElevated = GymCardElevated,
        ctaBackground = GymWhiteCta, ctaContent = GymWhiteCtaText, textMuted = GymTextTertiary,
        glassTint = Color(0x14FFFFFF), glassHighlight = Color(0x1FFFFFFF),
        ambientGlow = Color(0x2E93AE76), dangerMuted = GymDangerMuted,
        // v1.2.1: luminance-spread so the trio separates even for non-CB users
        sourcePlant = Color(0xFF7FB37E),
        sourceAnimal = Color(0xFFE3A76F),
        sourceSupplement = Color(0xFF8FC2E5))

    // ---------- LIGHT (daylight) ----------
    val light = TrackBratExtendedColors(
        water = Color(0xFF2E78AD), waterDeep = Color(0xFF1D547D), waterContainer = Color(0xFFE6F1F8),
        protein = Color(0xFFB56B3E), proteinDeep = Color(0xFF834721), proteinContainer = Color(0xFFF6ECE6),
        carbs = Color(0xFFA27B38), carbsContainer = Color(0xFFF7F2E6),
        fat = Color(0xFF806658), fatContainer = Color(0xFFF2ECE9),
        calories = Color(0xFFAD693B), caloriesContainer = Color(0xFFF6EDE6),
        emerald = Color(0xFF5E7C44), emeraldDeep = Color(0xFF455E30), emeraldContainer = Color(0xFFEBF1E5),
        weightBlue = Color(0xFF2E78AD),
        cardBorder = Color(0xFFD9D9DE), cardBorderSubtle = Color(0xFFE5E5E8), cardElevated = Color(0xFFECECEE),
        ctaBackground = Color(0xFF141416), ctaContent = Color(0xFFF5F5F6), textMuted = Color(0xFF5A5A62),
        glassTint = Color(0x0F141416), glassHighlight = Color(0x66FFFFFF),
        ambientGlow = Color(0x2493AE76), dangerMuted = Color(0xFFB3474A),
        sourcePlant = Color(0xFF5E7C44),
        sourceAnimal = Color(0xFFB56B3E),
        sourceSupplement = Color(0xFF2E78AD))

    // ---------- NEON (dark cyberpunk) ----------
    val neon = TrackBratExtendedColors(
        water = Color(0xFF37D5FF), waterDeep = Color(0xFF0E7EA6), waterContainer = Color(0xFF0C1A26),
        protein = Color(0xFFFF9F45), proteinDeep = Color(0xFFB4531B), proteinContainer = Color(0xFF221407),
        carbs = Color(0xFFF2E96B), carbsContainer = Color(0xFF211E09),
        fat = Color(0xFFB58CFF), fatContainer = Color(0xFF1D1429),
        calories = Color(0xFFFF5E6C), caloriesContainer = Color(0xFF24080D),
        emerald = Color(0xFF3DFD9B), emeraldDeep = Color(0xFF1F6B52), emeraldContainer = Color(0xFF06231A),
        weightBlue = Color(0xFF6FE1FF),
        cardBorder = Color(0xFF31415E), cardBorderSubtle = Color(0xFF26324B), cardElevated = Color(0xFF1E2842),
        ctaBackground = Color(0xFF37D5FF), ctaContent = Color(0xFF06131A), textMuted = Color(0xFF7D92B5),
        glassTint = Color(0x1A37D5FF), glassHighlight = Color(0x3355FFFF),
        ambientGlow = Color(0x2E3DFD9B), dangerMuted = Color(0xFFFF7079),
        sourcePlant = Color(0xFF3DFD9B),
        sourceAnimal = Color(0xFFFF9F45),
        sourceSupplement = Color(0xFF37D5FF))

    // ---------- BLOSSOM (soft sakura pink) ----------
    val blossom = TrackBratExtendedColors(
        water = Color(0xFF7C9FD8), waterDeep = Color(0xFF3E679C), waterContainer = Color(0xFF1A2230),
        protein = Color(0xFFE58BB0), proteinDeep = Color(0xFF8D4A6C), proteinContainer = Color(0xFF2A1B24),
        carbs = Color(0xFFE5B7A0), carbsContainer = Color(0xFF281F1A),
        fat = Color(0xFFC9A9C4), fatContainer = Color(0xFF271A26),
        calories = Color(0xFFE8927C), caloriesContainer = Color(0xFF291713),
        emerald = Color(0xFF9FD0B0), emeraldDeep = Color(0xFF4A6B57), emeraldContainer = Color(0xFF1B2620),
        weightBlue = Color(0xFF9FB8E8),
        cardBorder = Color(0xFF443241), cardBorderSubtle = Color(0xFF362934), cardElevated = Color(0xFF2E222C),
        ctaBackground = Color(0xFFF5E4EC), ctaContent = Color(0xFF38212E), textMuted = Color(0xFFA08D9C),
        glassTint = Color(0x1AF0C4D8), glassHighlight = Color(0x33FFEBF5),
        ambientGlow = Color(0x33E58BB0), dangerMuted = Color(0xFFE0708C),
        sourcePlant = Color(0xFF9FD0B0),
        sourceAnimal = Color(0xFFE58BB0),
        sourceSupplement = Color(0xFF7C9FD8))

    // ---------- OCEAN (deep blue-teal) ----------
    val ocean = TrackBratExtendedColors(
        water = Color(0xFF5AB8E8), waterDeep = Color(0xFF1B5F8A), waterContainer = Color(0xFF0E1E29),
        protein = Color(0xFFE0A36C), proteinDeep = Color(0xFF8A5A2E), proteinContainer = Color(0xFF241A11),
        carbs = Color(0xFFD9C79A), carbsContainer = Color(0xFF242013),
        fat = Color(0xFFA5B8C9), fatContainer = Color(0xFF1B2530),
        calories = Color(0xFFE38D5A), caloriesContainer = Color(0xFF241610),
        emerald = Color(0xFF6FD3C1), emeraldDeep = Color(0xFF2F6A5F), emeraldContainer = Color(0xFF0E2622),
        weightBlue = Color(0xFF8CC9E8),
        cardBorder = Color(0xFF2A3B4A), cardBorderSubtle = Color(0xFF22303C), cardElevated = Color(0xFF1C2A36),
        ctaBackground = Color(0xFFDDEEF5), ctaContent = Color(0xFF0E1B24), textMuted = Color(0xFF7492A8),
        glassTint = Color(0x145AB8E8), glassHighlight = Color(0x2EA9E9F5),
        ambientGlow = Color(0x2E5AB8E8), dangerMuted = Color(0xFFE0798D),
        sourcePlant = Color(0xFF6FD3C1),
        sourceAnimal = Color(0xFFE0A36C),
        sourceSupplement = Color(0xFF5AB8E8))

    // ---------- FOREST (deep green, warm wood accents) ----------
    val forest = TrackBratExtendedColors(
        water = Color(0xFF6FAEC5), waterDeep = Color(0xFF2A5A70), waterContainer = Color(0xFF16232B),
        protein = Color(0xFFC08D57), proteinDeep = Color(0xFF77522F), proteinContainer = Color(0xFF231A10),
        carbs = Color(0xFFC2A876), carbsContainer = Color(0xFF221E11),
        fat = Color(0xFFA98570), fatContainer = Color(0xFF211710),
        calories = Color(0xFFC97E5B), caloriesContainer = Color(0xFF221511),
        emerald = Color(0xFF7FA96B), emeraldDeep = Color(0xFF3D5330), emeraldContainer = Color(0xFF18221A),
        weightBlue = Color(0xFF89AFC5),
        cardBorder = Color(0xFF2F3A2C), cardBorderSubtle = Color(0xFF262F23), cardElevated = Color(0xFF212A1F),
        ctaBackground = Color(0xFFE9EFD9), ctaContent = Color(0xFF1A2213), textMuted = Color(0xFF83957C),
        glassTint = Color(0x148FE38B), glassHighlight = Color(0x24F0FFF2),
        ambientGlow = Color(0x2E7FA96B), dangerMuted = Color(0xFFD16D70),
        sourcePlant = Color(0xFF7FA96B),
        sourceAnimal = Color(0xFFC08D57),
        sourceSupplement = Color(0xFF6FAEC5))

    // ---------- Colour-blind-safe sets (Okabe-Ito derived, dark base) ----------
    val cbProtan = TrackBratExtendedColors(
        water = Color(0xFF56B4E9), waterDeep = Color(0xFF2E7CA6), waterContainer = Color(0xFF10222D),
        protein = Color(0xFFF5A461), proteinDeep = Color(0xFF9C6A33), proteinContainer = Color(0xFF271D11),
        carbs = Color(0xFFEEE7C6), carbsContainer = Color(0xFF252315),
        fat = Color(0xFFB7A7D8), fatContainer = Color(0xFF1E1A2A),
        calories = Color(0xFFF5A461), caloriesContainer = Color(0xFF271D11),
        emerald = Color(0xFFF5A461), emeraldDeep = Color(0xFF6B4A24), emeraldContainer = Color(0xFF221A0E),
        weightBlue = Color(0xFF56B4E9),
        cardBorder = Color(0xFF2E2E33), cardBorderSubtle = Color(0xFF25252A), cardElevated = Color(0xFF1E1E23),
        ctaBackground = Color(0xFFF0E9DC), ctaContent = Color(0xFF17140E), textMuted = Color(0xFF8A8A92),
        glassTint = Color(0x14F5A461), glassHighlight = Color(0x1FFFFFFF),
        ambientGlow = Color(0x2E56B4E9), dangerMuted = Color(0xFFECD699),
        sourcePlant = Color(0xFF93C560),
        sourceAnimal = Color(0xFFF5A461),
        sourceSupplement = Color(0xFF56B4E9))

    val cbDeutan = TrackBratExtendedColors(
        water = Color(0xFF00A0D8), waterDeep = Color(0xFF0670A0), waterContainer = Color(0xFF0D1E28),
        protein = Color(0xFFF0A46B), proteinDeep = Color(0xFF9C6437), proteinContainer = Color(0xFF271A11),
        carbs = Color(0xFFE9DFAE), carbsContainer = Color(0xFF242115),
        fat = Color(0xFF9DA7D8), fatContainer = Color(0xFF1A1D2A),
        calories = Color(0xFFE5B26B), caloriesContainer = Color(0xFF261F10),
        emerald = Color(0xFFF0A46B), emeraldDeep = Color(0xFF6B4A24), emeraldContainer = Color(0xFF241A0E),
        weightBlue = Color(0xFF00A0D8),
        cardBorder = Color(0xFF2E2E33), cardBorderSubtle = Color(0xFF25252A), cardElevated = Color(0xFF1E1E23),
        ctaBackground = Color(0xFFEEE9DE), ctaContent = Color(0xFF17140E), textMuted = Color(0xFF8A8A92),
        glassTint = Color(0x1400A0D8), glassHighlight = Color(0x1FFFFFFF),
        ambientGlow = Color(0x2E00A0D8), dangerMuted = Color(0xFFECD699),
        sourcePlant = Color(0xFF93C560),
        sourceAnimal = Color(0xFFF0A46B),
        sourceSupplement = Color(0xFF00A0D8))

    val cbTritan = TrackBratExtendedColors(
        water = Color(0xFF00728F), waterDeep = Color(0xFF05455C), waterContainer = Color(0xFF0D1C24),
        protein = Color(0xFFB98C69), proteinDeep = Color(0xFF74543A), proteinContainer = Color(0xFF231A11),
        carbs = Color(0xFFC9C9B2), carbsContainer = Color(0xFF202015),
        fat = Color(0xFF9A7B5B), fatContainer = Color(0xFF1F1810),
        calories = Color(0xFFB98C69), caloriesContainer = Color(0xFF231A11),
        emerald = Color(0xFFB98C69), emeraldDeep = Color(0xFF5C4430), emeraldContainer = Color(0xFF1F180F),
        weightBlue = Color(0xFF00728F),
        cardBorder = Color(0xFF2E2E33), cardBorderSubtle = Color(0xFF25252A), cardElevated = Color(0xFF1E1E23),
        ctaBackground = Color(0xFFE9E4D8), ctaContent = Color(0xFF17140E), textMuted = Color(0xFF8A8A92),
        glassTint = Color(0x1400728F), glassHighlight = Color(0x1FFFFFFF),
        ambientGlow = Color(0x2E00728F), dangerMuted = Color(0xFFE3E3E3),
        sourcePlant = Color(0xFF8FAE8B),
        sourceAnimal = Color(0xFFB98C69),
        sourceSupplement = Color(0xFF00728F))
}
