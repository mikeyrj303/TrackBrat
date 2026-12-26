package com.example.data.local

import android.content.Context
import android.util.Log
import com.example.data.model.FoodSource
import com.example.data.model.ProteinCategory
import com.example.data.model.ProteinQualityScorer

/**
 * Loads all 561 open-source offline foods from GymMane's bundled `assets/data/foods.tsv`
 * along with their photorealistic 3D WebP stickers in `assets/food/<slug>.webp` and
 * real 9-essential-amino-acid profiles.
 *
 * Based on GymMane by InlitX (GPL-3.0).
 */
object GymManeFoodCatalog {
    private const val TSV_PATH = "data/foods.tsv"
    const val ASSET_PREFIX = "file:///android_asset/food/"

    fun loadAll(context: Context): List<FoodItemEntity> {
        return try {
            context.assets.open(TSV_PATH).bufferedReader(Charsets.UTF_8).use { reader ->
                val lines = reader.readLines().filter { it.isNotBlank() }
                if (lines.isEmpty()) return emptyList()
                val header = lines.first().split('\t')
                val colIndex = header.withIndex().associate { it.value to it.index }

                fun cell(cols: List<String>, key: String): String {
                    val idx = colIndex[key] ?: return ""
                    return if (idx in cols.indices) cols[idx].trim() else ""
                }

                fun num(cols: List<String>, key: String): Float =
                    cell(cols, key).toFloatOrNull() ?: 0f

                lines.drop(1).mapNotNull { line ->
                    val cols = line.split('\t')
                    if (cols.size < 20) return@mapNotNull null
                    val rawId = cell(cols, "id")
                    val nameEn = cell(cols, "en")
                    if (rawId.isEmpty() || nameEn.isEmpty()) return@mapNotNull null

                    val slug = rawId.substringAfter(':', rawId)
                    val kcal = num(cols, "k")
                    val protein = num(cols, "p")
                    val carbs = num(cols, "c")
                    val fat = num(cols, "f")
                    val fiber = num(cols, "fi")
                    val sugar = num(cols, "su")
                    val sodiumMg = num(cols, "na")
                    val satFat = num(cols, "sa")
                    val animalP = num(cols, "an")
                    val aaCsv = cell(cols, "aa")
                    val servingG = num(cols, "g").takeIf { it > 0f } ?: 100f
                    val cat = cell(cols, "cat")
                    val brandLabel = prettyCategory(cat)

                    val explicitProteinCat = when (cat) {
                        "dairy" -> ProteinCategory.DAIRY_WHEY
                        "meat", "fish", "egg" -> ProteinCategory.COMPLETE_ANIMAL
                        "legume" -> if (slug.contains("soy") || slug.contains("tofu") || slug.contains("edamame") || slug.contains("tempeh")) {
                            ProteinCategory.PLANT_COMPLETE
                        } else ProteinCategory.PLANT_COMPLEMENT
                        "fruit", "veg", "oil", "spice" -> if (protein < 2.5f) ProteinCategory.LOW_PROTEIN else null
                        else -> null
                    }

                    val assessment = ProteinQualityScorer.assess(
                        name = nameEn,
                        brand = brandLabel,
                        proteinPer100g = protein,
                        kcalPer100g = kcal,
                        explicitCategory = explicitProteinCat
                    )

                    FoodItemEntity(
                        id = "gm_$slug",
                        name = nameEn,
                        brand = brandLabel,
                        barcode = null,
                        servingSizeG = servingG,
                        kcalPer100g = kcal,
                        proteinPer100g = protein,
                        carbsPer100g = carbs,
                        fatPer100g = fat,
                        fiberPer100g = fiber,
                        sugarPer100g = sugar,
                        saturatedFatPer100g = satFat,
                        sodiumMgPer100g = sodiumMg,
                        source = FoodSource.BUILTIN.name,
                        proteinQualityScore = assessment.score,
                        pdcaas = assessment.pdcaas,
                        diaas = assessment.diaas,
                        leucinePer100g = assessment.leucinePer100g,
                        proteinCategory = assessment.category.name,
                        aminoProfileNote = assessment.note,
                        aminoCsv = aaCsv,
                        animalProteinPer100g = animalP,
                        foodCategory = cat,
                        imageUrl = "$ASSET_PREFIX$slug.webp",
                        isFavorite = false,
                        isCachedOffline = true,
                        lastUsedAt = 500L
                    )
                }
            }
        } catch (t: Throwable) {
            Log.e("GymManeFoodCatalog", "Failed to load foods.tsv", t)
            emptyList()
        }
    }

    private fun prettyCategory(cat: String): String = when (cat) {
        "meat" -> "Meat & Poultry"
        "fish" -> "Seafood"
        "egg" -> "Eggs"
        "dairy" -> "Dairy"
        "fruit" -> "Fruit"
        "veg" -> "Vegetable"
        "grain" -> "Grain & Starch"
        "legume" -> "Legume & Soy"
        "nut" -> "Nuts & Seeds"
        "oil" -> "Oils & Fats"
        "bakery" -> "Bakery"
        "sauce" -> "Sauces"
        "spice" -> "Herbs & Spices"
        "drink" -> "Beverage"
        "pantry" -> "Pantry"
        else -> "GymMane Offline"
    }
}
