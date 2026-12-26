package com.example.data.model

import kotlin.math.log10
import kotlin.math.roundToInt

enum class BiologicalSex(val label: String) {
    MALE("Male"),
    FEMALE("Female");

    companion object {
        fun fromName(name: String): BiologicalSex =
            entries.firstOrNull { it.name == name } ?: MALE
    }
}

enum class ActivityLevel(val label: String, val multiplier: Float, val shortDesc: String) {
    SEDENTARY("Sedentary", 1.2f, "Desk job, minimal exercise"),
    LIGHT("Light", 1.375f, "1–3 workouts / week"),
    MODERATE("Moderate", 1.55f, "3–5 workouts / week"),
    VERY_ACTIVE("Very Active", 1.725f, "6–7 hard workouts / week"),
    ATHLETE("Athlete", 1.9f, "Twice-daily training / physical job");

    companion object {
        fun fromName(name: String): ActivityLevel =
            entries.firstOrNull { it.name == name } ?: MODERATE
    }
}

enum class FitnessGoal(val label: String, val kcalAdjustment: Int, val defaultProteinPerKgLbm: Float) {
    CUT("Fat Loss", -450, 2.3f),
    RECOMP("Recomp", -150, 2.2f),
    MAINTAIN("Maintain", 0, 2.0f),
    LEAN_BULK("Lean Bulk", 250, 2.0f);

    companion object {
        fun fromName(name: String): FitnessGoal =
            entries.firstOrNull { it.name == name } ?: MAINTAIN
    }
}

data class CalculatedNutritionTargets(
    val bodyFatPct: Float,
    val leanBodyMassKg: Float,
    val bmrKcal: Int,
    val tdeeKcal: Int,
    val targetKcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val waterMl: Int,
    val sugarLimitG: Int,
    val sodiumLimitMg: Int,
    val formulaUsed: String
)

object BodyMetricsCalculator {

    /**
     * US Navy Circumference Method for Body Fat %.
     * Returns null if measurements are invalid for log10.
     */
    fun calculateNavyBodyFatPct(
        sex: BiologicalSex,
        heightCm: Float,
        neckCm: Float,
        waistCm: Float,
        hipCm: Float = 0f
    ): Float? {
        if (heightCm <= 90f || neckCm <= 15f || waistCm <= 30f) return null
        return try {
            val bf = when (sex) {
                BiologicalSex.MALE -> {
                    val diff = waistCm - neckCm
                    if (diff <= 1f) return null
                    495.0 / (1.0324 - 0.19077 * log10(diff.toDouble()) +
                        0.15456 * log10(heightCm.toDouble())) - 450.0
                }
                BiologicalSex.FEMALE -> {
                    if (hipCm <= 40f) return null
                    val sum = waistCm + hipCm - neckCm
                    if (sum <= 1f) return null
                    495.0 / (1.29579 - 0.35004 * log10(sum.toDouble()) +
                        0.22100 * log10(heightCm.toDouble())) - 450.0
                }
            }
            bf.toFloat().takeIf { it.isFinite() }?.coerceIn(3f, 60f)
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Calculates daily kcal, protein, carbs, fat, and water targets.
     * Uses Katch-McArdle when Body Fat % is provided (best accuracy for lifters),
     * falling back to Mifflin-St Jeor otherwise.
     */
    fun calculateTargets(
        sex: BiologicalSex,
        age: Int,
        heightCm: Float,
        weightKg: Float,
        bodyFatPct: Float?,
        activityLevel: ActivityLevel,
        goal: FitnessGoal,
        proteinPerKgLbmOverride: Float? = null
    ): CalculatedNutritionTargets {
        val safeWeight = weightKg.coerceIn(30f, 300f)
        val safeHeight = heightCm.coerceIn(110f, 240f)
        val safeAge = age.coerceIn(13, 100)
        val clampedBf = bodyFatPct?.coerceIn(3f, 60f)

        val (bmr, formula) = if (clampedBf != null) {
            val lbm = safeWeight * (1f - clampedBf / 100f)
            (370.0 + 21.6 * lbm) to "Katch-McArdle (LBM)"
        } else {
            val sexOffset = if (sex == BiologicalSex.MALE) 5.0 else -161.0
            (10.0 * safeWeight + 6.25 * safeHeight - 5.0 * safeAge + sexOffset) to "Mifflin-St Jeor"
        }

        val effectiveBf = clampedBf ?: if (sex == BiologicalSex.MALE) 18f else 26f
        val lbmKg = safeWeight * (1f - effectiveBf / 100f)
        val tdee = (bmr * activityLevel.multiplier).roundToInt()
        val floorKcal = if (sex == BiologicalSex.MALE) 1400 else 1200
        val targetKcal = (tdee + goal.kcalAdjustment).coerceAtLeast(floorKcal)

        val pFactor = (proteinPerKgLbmOverride ?: goal.defaultProteinPerKgLbm).coerceIn(1.4f, 3.0f)
        val proteinG = (lbmKg * pFactor).roundToInt().coerceIn(60, 320)

        // Fat ~25% of target kcal (min 0.7 g/kg for hormonal health)
        val fatFromPct = ((targetKcal * 0.25f) / 9f).roundToInt()
        val fatMin = (safeWeight * 0.65f).roundToInt()
        val fatG = maxOf(fatFromPct, fatMin).coerceIn(40, 150)

        // Remaining energy -> carbs
        val remainingKcal = (targetKcal - proteinG * 4 - fatG * 9).coerceAtLeast(200)
        val carbsG = (remainingKcal / 4f).roundToInt()

        // Water ~35 ml/kg + subtle activity adjustment, rounded to nearest 100 ml
        val rawWater = safeWeight * 35f + when (activityLevel) {
            ActivityLevel.SEDENTARY -> 0f
            ActivityLevel.LIGHT -> 250f
            ActivityLevel.MODERATE -> 450f
            ActivityLevel.VERY_ACTIVE -> 700f
            ActivityLevel.ATHLETE -> 950f
        }
        val waterMl = ((rawWater / 100f).roundToInt() * 100).coerceIn(1800, 6000)

        // WHO-aligned sugar cap (~8% of kcal / 4) and standard 2300mg sodium limit
        val sugarLimitG = ((targetKcal * 0.08f) / 4f).roundToInt().coerceIn(30, 80)

        return CalculatedNutritionTargets(
            bodyFatPct = effectiveBf,
            leanBodyMassKg = lbmKg,
            bmrKcal = bmr.roundToInt(),
            tdeeKcal = tdee,
            targetKcal = targetKcal,
            proteinG = proteinG,
            carbsG = carbsG,
            fatG = fatG,
            waterMl = waterMl,
            sugarLimitG = sugarLimitG,
            sodiumLimitMg = 2300,
            formulaUsed = formula
        )
    }
}
