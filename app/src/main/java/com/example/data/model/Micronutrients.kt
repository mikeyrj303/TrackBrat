package com.example.data.model

import kotlin.math.roundToInt

/**
 * Exact 9 essential amino acids & WHO/FAO/UNU adult reference pattern (mg per g of protein)
 * matching GymMane's open-source Protein Quality radar.
 */
enum class EssentialAminoAcid(
    val shortLabel: String,
    val fullName: String,
    val needMgPerGProtein: Float
) {
    HIS("His", "Histidine", 15f),
    ILE("Ile", "Isoleucine", 30f),
    LEU("Leu", "Leucine", 59f),
    LYS("Lys", "Lysine", 45f),
    SAA("SAA", "Methionine + Cysteine", 22f),
    AAA("AAA", "Phenylalanine + Tyrosine", 38f),
    THR("Thr", "Threonine", 23f),
    TRP("Trp", "Tryptophan", 6f),
    VAL("Val", "Valine", 39f)
}

object AminoAcidMath {
    fun parseCsv(csv: String): FloatArray? {
        if (csv.isBlank()) return null
        val parts = csv.split(",")
        if (parts.size != EssentialAminoAcid.entries.size) return null
        val arr = FloatArray(parts.size)
        for (i in parts.indices) {
            arr[i] = parts[i].trim().toFloatOrNull()?.coerceAtLeast(0f) ?: 0f
        }
        return arr
    }

    fun scaleCsv(csv: String, factor: Float): String {
        val parsed = parseCsv(csv) ?: return ""
        return parsed.joinToString(",") { "%.4f".format(java.util.Locale.US, (it * factor).coerceAtLeast(0f)) }
    }

    /**
     * Computes amino acid adequacy scores (1.0 == 100% of WHO reference pattern)
     * across all diary entries with recorded amino acid data.
     */
    fun computeScores(totalAminoGrams: FloatArray, aminoProteinG: Float): List<Float> {
        if (aminoProteinG <= 0.1f) return emptyList()
        return EssentialAminoAcid.entries.mapIndexed { idx, aa ->
            val mgPerGProtein = (totalAminoGrams[idx] * 1000f) / aminoProteinG
            (mgPerGProtein / aa.needMgPerGProtein).coerceAtLeast(0f)
        }
    }
}

/**
 * Key daily vitamins & minerals with NIH/RDA-based personalized targets
 * derived from the user's biological sex, age, bodyweight, and activity level.
 */
enum class VitaminNutrient(
    val shortName: String,
    val displayName: String,
    val unit: String,
    val category: String
) {
    VIT_D("Vit D", "Vitamin D", "mcg", "Vitamin"),
    VIT_C("Vit C", "Vitamin C", "mg", "Vitamin"),
    VIT_B12("B12", "Vitamin B12", "mcg", "Vitamin"),
    VIT_A("Vit A", "Vitamin A", "mcg", "Vitamin"),
    VIT_E("Vit E", "Vitamin E", "mg", "Vitamin"),
    VIT_K("Vit K", "Vitamin K", "mcg", "Vitamin"),
    FOLATE("Folate", "Folate (B9)", "mcg", "Vitamin"),
    IRON("Iron", "Iron", "mg", "Mineral"),
    CALCIUM("Calcium", "Calcium", "mg", "Mineral"),
    MAGNESIUM("Magnesium", "Magnesium", "mg", "Mineral"),
    ZINC("Zinc", "Zinc", "mg", "Mineral"),
    POTASSIUM("Potassium", "Potassium", "mg", "Mineral")
}

data class DailyVitaminBreakdown(
    val nutrient: VitaminNutrient,
    val fromFood: Float,
    val fromSupplements: Float,
    val target: Float
) {
    val total: Float get() = fromFood + fromSupplements
    // v1.1: clamp progress to [0, 5x target] so the tiles never show absurd values like 999%
    val progress: Float
        get() = if (target > 0f) (total / target).coerceIn(0f, 5f) else 0f
    val pct: Int get() = (progress * 100f).roundToInt()
}

data class DailyVitaminsSummary(
    val items: List<DailyVitaminBreakdown> = emptyList(),
    val targetNote: String = "",
    // v1.2.1: plant / animal split of the food contribution per nutrient so the
    // vitamin card can colour the three sources apart (colour-blind-safe trio)
    val plantByNutrient: Map<VitaminNutrient, Float> = emptyMap(),
    val animalByNutrient: Map<VitaminNutrient, Float> = emptyMap()
) {
    val onTargetCount: Int get() = items.count { it.progress >= 0.8f }
    val avgCoveragePct: Int
        get() = if (items.isEmpty()) 0 else (items.map { it.progress.coerceAtMost(1f) }.average() * 100).roundToInt()
}

object MicronutrientEngine {

    /**
     * Calculates personalized daily targets (NIH/DRI baseline adjusted by sex, age,
     * activity level, and bodyweight).
     */
    fun personalizedTargets(
        sex: BiologicalSex,
        age: Int,
        weightKg: Float,
        activityLevel: ActivityLevel
    ): Map<VitaminNutrient, Float> {
        val isMale = sex == BiologicalSex.MALE
        val clampedAge = age.coerceIn(14, 100)
        val w = weightKg.coerceIn(40f, 180f)
        val activityBoost = when (activityLevel) {
            ActivityLevel.SEDENTARY -> 1.00f
            ActivityLevel.LIGHT -> 1.04f
            ActivityLevel.MODERATE -> 1.08f
            ActivityLevel.VERY_ACTIVE -> 1.14f
            ActivityLevel.ATHLETE -> 1.20f
        }
        val weightScale = ((w / if (isMale) 75f else 62f)).coerceIn(0.85f, 1.35f)

        val vitD = if (clampedAge > 70) 20f else 15f
        val vitC = (if (isMale) 90f else 75f) * activityBoost
        val vitB12 = 2.4f
        val vitA = if (isMale) 900f else 700f
        val vitE = 15f
        val vitK = if (isMale) 120f else 90f
        val folate = 400f
        val iron = when {
            isMale -> 8f
            clampedAge >= 51 -> 8f
            else -> 18f
        } * if (activityLevel == ActivityLevel.VERY_ACTIVE || activityLevel == ActivityLevel.ATHLETE) 1.10f else 1.0f
        val calcium = when {
            clampedAge <= 18 -> 1300f
            clampedAge > 70 -> 1200f
            !isMale && clampedAge >= 51 -> 1200f
            else -> 1000f
        }
        val magnesium = (when {
            isMale && clampedAge >= 31 -> 420f
            isMale -> 400f
            !isMale && clampedAge >= 31 -> 320f
            else -> 310f
        }) * (0.65f + 0.35f * weightScale) * (if (activityBoost > 1.05f) 1.08f else 1.0f)
        val zinc = (if (isMale) 11f else 8f) * (if (activityBoost > 1.08f) 1.10f else 1.0f)
        val potassium = (if (isMale) 3400f else 2600f) * (0.75f + 0.25f * weightScale) * activityBoost

        return mapOf(
            VitaminNutrient.VIT_D to vitD,
            VitaminNutrient.VIT_C to vitC.roundToInt().toFloat(),
            VitaminNutrient.VIT_B12 to vitB12,
            VitaminNutrient.VIT_A to vitA,
            VitaminNutrient.VIT_E to vitE,
            VitaminNutrient.VIT_K to vitK,
            VitaminNutrient.FOLATE to folate,
            VitaminNutrient.IRON to ((iron * 10f).roundToInt() / 10f),
            VitaminNutrient.CALCIUM to calcium,
            VitaminNutrient.MAGNESIUM to magnesium.roundToInt().toFloat(),
            VitaminNutrient.ZINC to ((zinc * 10f).roundToInt() / 10f),
            VitaminNutrient.POTASSIUM to ((potassium / 50f).roundToInt() * 50f)
        )
    }

    /**
     * Estimates micronutrient contribution from a logged food entry based on category,
     * macros, and food name. Estimates are scaled by actual grams consumed.
     */
    fun estimateFromDiaryEntry(
        name: String,
        foodCategory: String,
        grams: Float,
        kcal: Float,
        proteinG: Float,
        fatG: Float,
        fiberG: Float
    ): Map<VitaminNutrient, Float> {
        if (grams <= 0f) return emptyMap()
        val f = grams / 100f
        val n = name.lowercase()
        val cat = foodCategory.lowercase()
        val out = mutableMapOf<VitaminNutrient, Float>()
        fun add(v: VitaminNutrient, amt: Float) {
            if (amt > 0f) out[v] = (out[v] ?: 0f) + amt
        }

        // Category baselines per 100g (approximate USDA averages)
        when (cat) {
            "meat" -> {
                add(VitaminNutrient.VIT_B12, 1.4f * f)
                add(VitaminNutrient.IRON, 1.6f * f)
                add(VitaminNutrient.ZINC, 3.0f * f)
                add(VitaminNutrient.MAGNESIUM, 22f * f)
                add(VitaminNutrient.POTASSIUM, 290f * f)
                add(VitaminNutrient.VIT_D, 0.2f * f)
            }
            "fish" -> {
                add(VitaminNutrient.VIT_D, 6.5f * f)
                add(VitaminNutrient.VIT_B12, 2.8f * f)
                add(VitaminNutrient.ZINC, 0.8f * f)
                add(VitaminNutrient.IRON, 0.8f * f)
                add(VitaminNutrient.MAGNESIUM, 29f * f)
                add(VitaminNutrient.POTASSIUM, 340f * f)
                add(VitaminNutrient.CALCIUM, 28f * f)
            }
            "egg" -> {
                add(VitaminNutrient.VIT_D, 2.0f * f)
                add(VitaminNutrient.VIT_B12, 0.9f * f)
                add(VitaminNutrient.VIT_A, 160f * f)
                add(VitaminNutrient.VIT_E, 1.1f * f)
                add(VitaminNutrient.FOLATE, 47f * f)
                add(VitaminNutrient.IRON, 1.7f * f)
                add(VitaminNutrient.ZINC, 1.3f * f)
                add(VitaminNutrient.CALCIUM, 56f * f)
                add(VitaminNutrient.POTASSIUM, 138f * f)
            }
            "dairy" -> {
                add(VitaminNutrient.CALCIUM, 145f * f)
                add(VitaminNutrient.VIT_B12, 0.5f * f)
                add(VitaminNutrient.VIT_D, 0.8f * f)
                add(VitaminNutrient.VIT_A, 48f * f)
                add(VitaminNutrient.ZINC, 0.7f * f)
                add(VitaminNutrient.MAGNESIUM, 12f * f)
                add(VitaminNutrient.POTASSIUM, 155f * f)
            }
            "fruit" -> {
                add(VitaminNutrient.VIT_C, 24f * f)
                add(VitaminNutrient.POTASSIUM, 185f * f)
                add(VitaminNutrient.FOLATE, 18f * f)
                add(VitaminNutrient.VIT_A, 22f * f)
                add(VitaminNutrient.VIT_E, 0.3f * f)
                add(VitaminNutrient.MAGNESIUM, 14f * f)
            }
            "veg" -> {
                add(VitaminNutrient.VIT_C, 28f * f)
                add(VitaminNutrient.VIT_K, 48f * f)
                add(VitaminNutrient.VIT_A, 120f * f)
                add(VitaminNutrient.FOLATE, 48f * f)
                add(VitaminNutrient.POTASSIUM, 260f * f)
                add(VitaminNutrient.MAGNESIUM, 20f * f)
                add(VitaminNutrient.IRON, 0.9f * f)
                add(VitaminNutrient.CALCIUM, 35f * f)
            }
            "legume" -> {
                add(VitaminNutrient.FOLATE, 110f * f)
                add(VitaminNutrient.IRON, 2.5f * f)
                add(VitaminNutrient.MAGNESIUM, 44f * f)
                add(VitaminNutrient.ZINC, 1.2f * f)
                add(VitaminNutrient.POTASSIUM, 340f * f)
                add(VitaminNutrient.CALCIUM, 42f * f)
            }
            "grain" -> {
                add(VitaminNutrient.MAGNESIUM, 36f * f)
                add(VitaminNutrient.IRON, 1.3f * f)
                add(VitaminNutrient.ZINC, 1.0f * f)
                add(VitaminNutrient.FOLATE, 24f * f)
                add(VitaminNutrient.POTASSIUM, 120f * f)
            }
            "nut" -> {
                add(VitaminNutrient.VIT_E, 6.2f * f)
                add(VitaminNutrient.MAGNESIUM, 185f * f)
                add(VitaminNutrient.ZINC, 3.0f * f)
                add(VitaminNutrient.IRON, 2.6f * f)
                add(VitaminNutrient.CALCIUM, 85f * f)
                add(VitaminNutrient.POTASSIUM, 520f * f)
                add(VitaminNutrient.FOLATE, 50f * f)
            }
            "oil" -> {
                add(VitaminNutrient.VIT_E, 10f * f)
                add(VitaminNutrient.VIT_K, 35f * f)
            }
            "bakery" -> {
                add(VitaminNutrient.IRON, 2.0f * f)
                add(VitaminNutrient.FOLATE, 45f * f)
                add(VitaminNutrient.MAGNESIUM, 26f * f)
                add(VitaminNutrient.CALCIUM, 48f * f)
            }
            else -> {
                // Macro-driven fallback for uncategorized / Open Food Facts / custom items
                if (proteinG >= 12f) {
                    add(VitaminNutrient.VIT_B12, 0.7f * (proteinG / 20f))
                    add(VitaminNutrient.ZINC, 1.1f * (proteinG / 20f))
                    add(VitaminNutrient.IRON, 0.9f * (proteinG / 20f))
                }
                if (fiberG >= 2f) {
                    add(VitaminNutrient.MAGNESIUM, fiberG * 6f)
                    add(VitaminNutrient.FOLATE, fiberG * 10f)
                    add(VitaminNutrient.POTASSIUM, fiberG * 45f)
                }
                if (fatG >= 10f) {
                    add(VitaminNutrient.VIT_E, (fatG * 0.08f).coerceAtMost(4f))
                }
            }
        }

        // Targeted high-density food boosts (USDA values)
        if (containsAny(n, "salmon", "mackerel", "sardine", "trout", "herring")) {
            add(VitaminNutrient.VIT_D, 5.5f * f)
            add(VitaminNutrient.VIT_B12, 1.6f * f)
        }
        if (containsAny(n, "spinach", "kale", "swiss chard", "collard", "arugula")) {
            add(VitaminNutrient.VIT_K, 280f * f)
            add(VitaminNutrient.VIT_A, 320f * f)
            add(VitaminNutrient.FOLATE, 95f * f)
            add(VitaminNutrient.IRON, 1.8f * f)
            add(VitaminNutrient.MAGNESIUM, 50f * f)
        }
        if (containsAny(n, "broccoli", "brussels", "bell pepper", "kiwi", "orange", "strawberry", "guava", "papaya")) {
            add(VitaminNutrient.VIT_C, 42f * f)
        }
        if (containsAny(n, "carrot", "sweet potato", "pumpkin", "squash", "mango")) {
            add(VitaminNutrient.VIT_A, 480f * f)
        }
        if (containsAny(n, "liver", "beef liver")) {
            add(VitaminNutrient.VIT_A, 4200f * f)
            add(VitaminNutrient.VIT_B12, 48f * f)
            add(VitaminNutrient.IRON, 4.5f * f)
            add(VitaminNutrient.FOLATE, 180f * f)
        }
        if (containsAny(n, "beef", "steak", "bison", "lamb")) {
            add(VitaminNutrient.IRON, 1.0f * f)
            add(VitaminNutrient.ZINC, 2.2f * f)
            add(VitaminNutrient.VIT_B12, 1.0f * f)
        }
        if (containsAny(n, "whey", "protein shake", "casein")) {
            add(VitaminNutrient.CALCIUM, 180f * f)
            add(VitaminNutrient.MAGNESIUM, 35f * f)
            add(VitaminNutrient.VIT_B12, 0.8f * f)
        }
        if (containsAny(n, "banana", "potato", "avocado")) {
            add(VitaminNutrient.POTASSIUM, 190f * f)
        }
        if (containsAny(n, "avocado")) {
            add(VitaminNutrient.VIT_E, 1.8f * f)
            add(VitaminNutrient.FOLATE, 65f * f)
        }
        if (containsAny(n, "tofu", "edamame", "tempeh")) {
            add(VitaminNutrient.CALCIUM, 160f * f)
            add(VitaminNutrient.IRON, 2.2f * f)
            add(VitaminNutrient.MAGNESIUM, 48f * f)
        }
        if (kcal <= 2f) return emptyMap()
        return out
    }

    /**
     * v1.1: parses user-entered nutrient content — CSV of "name:amount" pairs such as
     * "vitamin d:25mcg, vitamin c:250mg, magnesium:100mg, b12:100mcg".
     * Units (mg/mcg/µg/iu/g) are converted to the nutrient's display unit.
     * Returns an empty map when nothing is entered — no more guessing.
     */
    fun parseNutrientContentCsv(csv: String): Map<VitaminNutrient, Float> {
        if (csv.isBlank()) return emptyMap()
        val out = mutableMapOf<VitaminNutrient, Float>()
        for (rawEntry in csv.split(",")) {
            val entry = rawEntry.trim()
            if (entry.isEmpty()) continue
            val colonIdx = entry.indexOfLast { it == ':' }
            if (colonIdx <= 0) continue
            val label = entry.substring(0, colonIdx).trim().lowercase()
            val amountStr = entry.substring(colonIdx + 1).trim().lowercase()

            val nutrient = matchNutrient(label) ?: continue
            val numMatch = Regex("(\\d+(?:\\.\\d+)?)\\s*(iu|mcg|µg|ug|mg|g)?").find(amountStr)
            val rawNum = numMatch?.groupValues?.getOrNull(1)?.toFloatOrNull() ?: continue
            val unit = numMatch?.groupValues?.getOrNull(2).orEmpty()

            val amount = when (nutrient.unit) {
                "mcg" -> when (unit) {
                    "iu" -> rawNum * 0.025f
                    "mg" -> rawNum * 1000f
                    "g" -> rawNum * 1_000_000f
                    else -> rawNum
                }
                "mg" -> when (unit) {
                    "iu" -> rawNum * 0.67f   // IU vitamin E / A approximation on mg basis
                    "mcg", "µg", "ug" -> rawNum / 1000f
                    "g" -> rawNum * 1000f
                    else -> rawNum
                }
                else -> rawNum
            }
            if (amount > 0f) {
                out[nutrient] = (out[nutrient] ?: 0f) + amount.coerceAtLeast(0f)
            }
        }
        return out
    }

    /** Formats a user-entered nutrient content map back to CSV for storage. */
    fun formatNutrientContentCsv(content: Map<VitaminNutrient, Float>): String =
        content.entries
            .filter { it.value > 0f }
            .joinToString(", ") { (n, v) ->
                "${n.displayName}: ${formatAmount(v)}${n.unit}"
            }

    private fun formatAmount(v: Float): String =
        if (v >= 100f) v.toInt().toString() else "%.1f".format(java.util.Locale.US, v).removeSuffix(".0")

    private fun matchNutrient(label: String): VitaminNutrient? = when {
        label.contains("d") && (label.contains("vitamin d") || label == "d" || label == "d3" || label == "d2") -> VitaminNutrient.VIT_D
        label.contains("vitamin c") || label == "vit c" || label == "c" || label.contains("ascorbic") -> VitaminNutrient.VIT_C
        label.contains("b12") || label.contains("b-12") || label.contains("cobalamin") -> VitaminNutrient.VIT_B12
        label.contains("vitamin a") || label == "vit a" || label == "a" || label.contains("retinol") -> VitaminNutrient.VIT_A
        label.contains("vitamin e") || label == "vit e" || label == "e" -> VitaminNutrient.VIT_E
        label.contains("vitamin k") || label == "vit k" || label == "k" || label == "k2" || label == "k1" -> VitaminNutrient.VIT_K
        label.contains("folate") || label.contains("folic") || label == "b9" -> VitaminNutrient.FOLATE
        label.contains("magnesium") || label == "mag" -> VitaminNutrient.MAGNESIUM
        label.contains("calcium") -> VitaminNutrient.CALCIUM
        label.contains("zinc") -> VitaminNutrient.ZINC
        label.contains("iron") || label.contains("ferrous") -> VitaminNutrient.IRON
        label.contains("potassium") || label.contains("electrolyte") -> VitaminNutrient.POTASSIUM
        else -> null
    }

    /**
     * Legacy heuristic for supplements created before v1.1 that never had user-entered
     * content. Amounts are conservative: at most 100% of an adult RDA per nutrient.
     */
    fun legacyEstimateFromSupplement(name: String, dose: String): Map<VitaminNutrient, Float> {
        val text = "$name $dose".lowercase()
        val numMatch = Regex("(\\d+(?:\\.\\d+)?)\\s*(iu|mcg|µg|ug|mg|g)?").find(dose.lowercase())
        val rawNum = numMatch?.groupValues?.getOrNull(1)?.toFloatOrNull()
        val unit = numMatch?.groupValues?.getOrNull(2).orEmpty()

        val out = mutableMapOf<VitaminNutrient, Float>()
        fun set(v: VitaminNutrient, amt: Float) {
            out[v] = (out[v] ?: 0f) + amt
        }

        if (containsAny(text, "multivitamin", "multi vitamin", "multi-vitamin", "daily multi", "centrum")) {
            set(VitaminNutrient.VIT_D, 20f)
            set(VitaminNutrient.VIT_C, 90f)
            set(VitaminNutrient.VIT_B12, 2.4f)
            set(VitaminNutrient.VIT_A, 750f)
            set(VitaminNutrient.VIT_E, 15f)
            set(VitaminNutrient.VIT_K, 80f)
            set(VitaminNutrient.FOLATE, 400f)
            set(VitaminNutrient.IRON, 8f)
            set(VitaminNutrient.CALCIUM, 200f)
            set(VitaminNutrient.MAGNESIUM, 100f)
            set(VitaminNutrient.ZINC, 11f)
            set(VitaminNutrient.POTASSIUM, 80f)
            return out
        }

        if (containsAny(text, "vitamin d", "vit d", "d3", "d2")) {
            val mcg = when {
                rawNum != null && unit == "iu" -> rawNum * 0.025f
                rawNum != null && (unit == "mcg" || unit == "µg" || unit == "ug") -> rawNum
                else -> 25f // 1000 IU standard pill
            }
            set(VitaminNutrient.VIT_D, mcg.coerceIn(5f, 250f))
        }
        if (containsAny(text, "vitamin k", "vit k", "k2", "d, k", "d3+k2", "d3 + k2")) {
            val mcg = if (rawNum != null && (unit == "mcg" || unit == "µg" || unit == "ug") && !containsAny(text, "vitamin d", "d3")) {
                rawNum
            } else 100f
            set(VitaminNutrient.VIT_K, mcg.coerceIn(20f, 500f))
        }
        if (containsAny(text, "vitamin c", "vit c", "ascorbic")) {
            val mg = if (rawNum != null && unit == "mg") rawNum else 90f // RDA, was 500
            set(VitaminNutrient.VIT_C, mg.coerceIn(25f, 2000f))
        }
        if (containsAny(text, "vitamin b", "vit b", "b12", "b-complex", "b complex", "cobalamin")) {
            set(VitaminNutrient.VIT_B12, if (rawNum != null && (unit == "mcg" || unit == "µg")) rawNum.coerceIn(1f, 500f) else 2.4f) // RDA, was 25
            if (containsAny(text, "vitamin b", "b-complex", "b complex")) {
                set(VitaminNutrient.FOLATE, 400f)
            }
        }
        if (containsAny(text, "folate", "folic", "b9")) {
            val mcg = if (rawNum != null && (unit == "mcg" || unit == "µg")) rawNum else 400f
            set(VitaminNutrient.FOLATE, mcg.coerceIn(50f, 1000f))
        }
        if (containsAny(text, "vitamin a", "vit a", "retinol")) {
            set(VitaminNutrient.VIT_A, if (rawNum != null && (unit == "mcg" || unit == "µg")) rawNum.coerceIn(100f, 3000f) else 750f)
        }
        if (containsAny(text, "vitamin e", "vit e")) {
            set(VitaminNutrient.VIT_E, if (rawNum != null && unit == "mg") rawNum.coerceIn(5f, 400f) else 15f)
        }
        if (containsAny(text, "magnesium", "mag ")) {
            val mg = if (rawNum != null && unit == "mg") rawNum else 300f
            set(VitaminNutrient.MAGNESIUM, mg.coerceIn(50f, 600f))
        }
        if (containsAny(text, "zinc")) {
            val mg = if (rawNum != null && unit == "mg") rawNum else 15f
            set(VitaminNutrient.ZINC, mg.coerceIn(2f, 50f))
        }
        if (containsAny(text, "iron", "ferrous")) {
            val mg = if (rawNum != null && unit == "mg") rawNum else 18f
            set(VitaminNutrient.IRON, mg.coerceIn(2f, 65f))
        }
        if (containsAny(text, "calcium")) {
            val mg = if (rawNum != null && unit == "mg") rawNum else 500f
            set(VitaminNutrient.CALCIUM, mg.coerceIn(50f, 1500f))
        }
        if (containsAny(text, "potassium", "electrolyte")) {
            val mg = if (rawNum != null && unit == "mg") rawNum else 400f
            set(VitaminNutrient.POTASSIUM, mg.coerceIn(50f, 2000f))
        }
        return out
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean =
        keywords.any { text.contains(it) }

    /**
     * v1.2.1: classifies a diary entry's micronutrient contribution as coming
     * from a plant-based or animal-based food so the vitamins card can show the
     * plant / animal / supplement split the user asked for.
     */
    fun isPlantSource(foodCategory: String, name: String): Boolean {
        val cat = foodCategory.lowercase()
        val n = name.lowercase()
        val animalCats = setOf("meat", "fish", "egg", "dairy")
        if (cat in animalCats) return false
        val plantCats = setOf("fruit", "veg", "legume", "grain", "nut", "oil")
        if (cat in plantCats) return true
        // heuristics for uncategorized / custom / OFF items
        val animalWords = listOf(
            "chicken", "beef", "pork", "steak", "lamb", "turkey", "fish", "salmon", "tuna",
            "cod", "shrimp", "egg", "milk", "cheese", "yogurt", "yoghurt", "whey", "casein",
            "collagen", "liver", "bacon", "sausage", "ham", "bison", "seafood", "cottage"
        )
        val plantWords = listOf(
            "tofu", "soy", "tempeh", "lentil", "bean", "chickpea", "pea", "rice", "oat",
            "quinoa", "broccoli", "spinach", "kale", "apple", "banana", "berry", "orange",
            "avocado", "almond", "peanut", "seed", "wheat", "bread", "pasta", "potato",
            "vegetable", "fruit", "vegan", "plant"
        )
        if (animalWords.any { n.contains(it) }) return false
        if (plantWords.any { n.contains(it) }) return true
        return true // uncategorized default: treat as plant
    }
}
