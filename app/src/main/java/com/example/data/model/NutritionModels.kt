package com.example.data.model

/**
 * Science-based protein quality classification matching GymMane's protein profile concept.
 */
enum class ProteinCategory(
    val displayName: String,
    val shortLabel: String,
    val defaultPdcaas: Float,
    val defaultDiaas: Float,
    val leucineFraction: Float,
    val isComplete: Boolean,
    val description: String
) {
    DAIRY_WHEY(
        displayName = "Dairy & Whey",
        shortLabel = "Whey/Dairy",
        defaultPdcaas = 1.00f,
        defaultDiaas = 1.15f,
        leucineFraction = 0.112f,
        isComplete = true,
        description = "Fast-digesting complete protein with top leucine density for muscle protein synthesis."
    ),
    COMPLETE_ANIMAL(
        displayName = "Complete Animal",
        shortLabel = "Animal",
        defaultPdcaas = 1.00f,
        defaultDiaas = 1.08f,
        leucineFraction = 0.088f,
        isComplete = true,
        description = "High bioavailability meat, poultry, fish, or egg protein with full essential amino profile."
    ),
    PLANT_COMPLETE(
        displayName = "Complete Plant",
        shortLabel = "Plant+",
        defaultPdcaas = 0.92f,
        defaultDiaas = 0.90f,
        leucineFraction = 0.080f,
        isComplete = true,
        description = "Soy, pea-rice blends, quinoa, or edamame providing all 9 essential amino acids."
    ),
    PLANT_COMPLEMENT(
        displayName = "Incomplete Plant",
        shortLabel = "Plant",
        defaultPdcaas = 0.65f,
        defaultDiaas = 0.62f,
        leucineFraction = 0.068f,
        isComplete = false,
        description = "Legumes, grains, nuts, or seeds — pair with complementary sources for a full EAA profile."
    ),
    COLLAGEN(
        displayName = "Collagen / Gelatin",
        shortLabel = "Collagen",
        defaultPdcaas = 0.08f,
        defaultDiaas = 0.10f,
        leucineFraction = 0.027f,
        isComplete = false,
        description = "Great for joints & skin, but lacks tryptophan and is low in leucine for muscle building."
    ),
    LOW_PROTEIN(
        displayName = "Trace Protein",
        shortLabel = "Trace",
        defaultPdcaas = 0.55f,
        defaultDiaas = 0.50f,
        leucineFraction = 0.060f,
        isComplete = false,
        description = "Primary energy/fiber food with minimal protein contribution."
    );

    companion object {
        fun fromName(name: String): ProteinCategory =
            entries.firstOrNull { it.name == name } ?: COMPLETE_ANIMAL
    }
}

enum class MealType(val displayName: String, val shortName: String, val sortOrder: Int) {
    BREAKFAST("Breakfast", "AM", 0),
    LUNCH("Lunch", "Noon", 1),
    DINNER("Dinner", "PM", 2),
    SNACK("Snacks", "Snack", 3);

    companion object {
        fun fromName(name: String): MealType =
            entries.firstOrNull { it.name == name } ?: LUNCH
    }
}

enum class FoodSource(val badge: String) {
    OPEN_FOOD_FACTS("Open Food Facts"),
    CUSTOM("Custom"),
    BUILTIN("Offline Staple"),
    CACHED("Saved Offline");

    companion object {
        fun fromName(name: String): FoodSource =
            entries.firstOrNull { it.name == name } ?: CACHED
    }
}

enum class SupplementTiming(val label: String) {
    MORNING("Morning"),
    PRE_WORKOUT("Pre-Workout"),
    POST_WORKOUT("Post-Workout"),
    WITH_MEAL("With Meal"),
    EVENING("Evening");

    companion object {
        fun fromName(name: String): SupplementTiming =
            entries.firstOrNull { it.name == name } ?: MORNING
    }
}

data class ProteinAssessment(
    val score: Int,
    val pdcaas: Float,
    val diaas: Float,
    val leucinePer100g: Float,
    val category: ProteinCategory,
    val note: String
)

object ProteinQualityScorer {
    fun assess(
        name: String,
        brand: String = "",
        ingredients: String = "",
        proteinPer100g: Float,
        kcalPer100g: Float,
        explicitCategory: ProteinCategory? = null
    ): ProteinAssessment {
        val text = "$name $brand $ingredients".lowercase()

        val category = explicitCategory ?: when {
            proteinPer100g < 2.5f -> ProteinCategory.LOW_PROTEIN
            containsAny(text, "collagen", "gelatin", "bone broth", "hydrolyzed collagen") ->
                ProteinCategory.COLLAGEN
            containsAny(
                text,
                "whey", "isolate", "casein", "skyr", "greek yogurt", "yogurt", "yoghurt",
                "cottage cheese", "milk", "cheese", "ricotta", "kefir", "quark", "dairy"
            ) -> ProteinCategory.DAIRY_WHEY
            containsAny(
                text,
                "chicken", "turkey", "beef", "steak", "pork", "lamb", "egg", "eggs",
                "salmon", "tuna", "cod", "fish", "shrimp", "prawn", "sardine", "mackerel",
                "bison", "venison", "meat", "duck", "tilapia", "trout"
            ) -> ProteinCategory.COMPLETE_ANIMAL
            containsAny(
                text,
                "soy", "tofu", "tempeh", "edamame", "quinoa", "hemp", "buckwheat",
                "pea and rice", "pea-rice", "vegan protein", "plant protein", "mycoprotein", "seitan"
            ) -> ProteinCategory.PLANT_COMPLETE
            containsAny(
                text,
                "lentil", "bean", "chickpea", "hummus", "oat", "rice", "wheat", "bread",
                "pasta", "almond", "peanut", "walnut", "cashew", "seed", "chia", "flax",
                "pea", "nut", "cereal", "granola", "bar", "corn"
            ) -> ProteinCategory.PLANT_COMPLEMENT
            proteinPer100g >= 18f -> ProteinCategory.COMPLETE_ANIMAL
            else -> ProteinCategory.PLANT_COMPLEMENT
        }

        val effectiveProteinRatio = if (kcalPer100g > 0f) {
            (proteinPer100g * 4f / kcalPer100g).coerceIn(0f, 1f)
        } else 0f

        val baseQuality = (category.defaultDiaas.coerceAtMost(1.15f) / 1.15f) * 85f
        val densityBonus = (effectiveProteinRatio * 15f)
        val rawScore = (baseQuality + densityBonus).toInt().coerceIn(5, 100)
        val score = if (category == ProteinCategory.LOW_PROTEIN) {
            (rawScore * 0.65f).toInt().coerceIn(10, 58)
        } else {
            rawScore
        }

        val leucinePer100g = proteinPer100g * category.leucineFraction
        val leucinePer30gProtein = 30f * category.leucineFraction
        val note = when (category) {
            ProteinCategory.DAIRY_WHEY ->
                "Est. ${"%.1f".format(leucinePer30gProtein)}g leucine per 30g protein • Rapid MPS trigger"
            ProteinCategory.COMPLETE_ANIMAL ->
                "Full EAA profile • Est. ${"%.1f".format(leucinePer30gProtein)}g leucine per 30g protein"
            ProteinCategory.PLANT_COMPLETE ->
                "Complete plant profile • Digestibility ~${(category.defaultPdcaas * 100).toInt()}%"
            ProteinCategory.PLANT_COMPLEMENT ->
                "Pair with dairy, eggs, or complementary grain/legume to boost EAA score"
            ProteinCategory.COLLAGEN ->
                "Incomplete for muscle synthesis — count separately from daily target if strict"
            ProteinCategory.LOW_PROTEIN ->
                "Low protein density — great as a carb/fat/micronutrient base"
        }

        return ProteinAssessment(
            score = score,
            pdcaas = category.defaultPdcaas,
            diaas = category.defaultDiaas,
            leucinePer100g = leucinePer100g,
            category = category,
            note = note
        )
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean =
        keywords.any { text.contains(it) }
}
