package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.FoodSource
import com.example.data.model.ProteinCategory
import com.example.data.model.ProteinQualityScorer

@Database(
    entities = [
        FoodItemEntity::class,
        DiaryEntryEntity::class,
        SavedMealEntity::class,
        WaterLogEntity::class,
        ProteinShakeLogEntity::class,
        SupplementEntity::class,
        SupplementLogEntity::class,
        WeightLogEntity::class,
        WorkoutBurnEntity::class,
        MealPrepBatchEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class TrackBratDatabase : RoomDatabase() {
    abstract fun foodDao(): FoodDao
    abstract fun diaryDao(): DiaryDao
    abstract fun savedMealDao(): SavedMealDao
    abstract fun hydrationDao(): HydrationAndShakeDao
    abstract fun supplementDao(): SupplementDao
    abstract fun biometricsDao(): BiometricsDao
    abstract fun mealPrepDao(): MealPrepDao

    companion object {
        @Volatile
        private var instance: TrackBratDatabase? = null

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE foods ADD COLUMN aminoCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE foods ADD COLUMN animalProteinPer100g REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE foods ADD COLUMN foodCategory TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN aminoCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN animalProteinG REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN foodCategory TEXT NOT NULL DEFAULT ''")
            }
        }

        // v1.1.0: supplements gain scheduling, icon type, water pairing and user-entered nutrient content
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE supplements ADD COLUMN scheduleType TEXT NOT NULL DEFAULT 'DAILY'")
                db.execSQL("ALTER TABLE supplements ADD COLUMN scheduleDays TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE supplements ADD COLUMN intervalDays INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE supplements ADD COLUMN iconType TEXT NOT NULL DEFAULT 'MEDICINE'")
                db.execSQL("ALTER TABLE supplements ADD COLUMN waterWithTakeMl INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE supplements ADD COLUMN nutrientContentCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE supplements ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
                // base date for INTERVAL schedules on pre-existing rows: fall back to now
                db.execSQL("UPDATE supplements SET createdAt = CAST(strftime('%s','now') AS INTEGER) * 1000 WHERE createdAt = 0")
            }
        }

        // v1.3.0: one weigh-in per day. Older builds could insert several rows for the
        // same date (the calculator popup logged a weight on every completion and Health
        // Connect syncs stored every reading), so keep the newest row of each day before
        // adding the unique index that makes the rule permanent.
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "DELETE FROM weight_logs WHERE id NOT IN (SELECT COALESCE(" +
                        "MAX(CASE WHEN source = 'LOCAL' THEN id END), MAX(id)) " +
                        "FROM weight_logs GROUP BY dateIso)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_weight_logs_dateIso` " +
                        "ON `weight_logs` (`dateIso`)"
                )
            }
        }

        fun getInstance(context: Context): TrackBratDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TrackBratDatabase::class.java,
                    "trackbrat.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

object SeedCatalog {
    fun buildBuiltinFoods(): List<FoodItemEntity> {
        data class Seed(
            val id: String,
            val name: String,
            val brand: String,
            val serving: Float,
            val kcal: Float,
            val protein: Float,
            val carbs: Float,
            val fat: Float,
            val fiber: Float = 0f,
            val sugar: Float = 0f,
            val sodiumMg: Float = 0f,
            val cat: ProteinCategory,
            val fav: Boolean = false,
            val imageRes: String
        )

        val seeds = listOf(
            Seed("builtin_chicken_breast", "Chicken Breast (Cooked)", "Whole Food", 150f, 165f, 31.0f, 0f, 3.6f, 0f, 0f, 74f, ProteinCategory.COMPLETE_ANIMAL, true, "res://food_chicken_breast"),
            Seed("builtin_whey_isolate", "Whey Protein Isolate", "Supplement", 30f, 375f, 84.0f, 4.0f, 1.8f, 0f, 1.5f, 160f, ProteinCategory.DAIRY_WHEY, true, "res://food_whey_isolate"),
            Seed("builtin_greek_yogurt", "Greek Yogurt 0% Fat", "Dairy", 170f, 59f, 10.2f, 3.6f, 0.4f, 0f, 3.2f, 36f, ProteinCategory.DAIRY_WHEY, true, "res://food_greek_yogurt"),
            Seed("builtin_eggs_whole", "Whole Eggs (Large)", "Whole Food", 100f, 143f, 12.6f, 0.7f, 9.5f, 0f, 0.4f, 142f, ProteinCategory.COMPLETE_ANIMAL, true, "res://food_eggs_whole"),
            Seed("builtin_egg_whites", "Liquid Egg Whites", "Whole Food", 150f, 52f, 10.9f, 0.7f, 0.2f, 0f, 0.7f, 166f, ProteinCategory.COMPLETE_ANIMAL, false, "res://food_egg_whites"),
            Seed("builtin_salmon", "Atlantic Salmon Fillet", "Seafood", 150f, 208f, 20.4f, 0f, 13.4f, 0f, 0f, 59f, ProteinCategory.COMPLETE_ANIMAL, false, "res://food_salmon"),
            Seed("builtin_lean_beef", "Ground Beef 90/10 (Cooked)", "Meat", 150f, 217f, 26.1f, 0f, 11.8f, 0f, 0f, 66f, ProteinCategory.COMPLETE_ANIMAL, false, "res://food_lean_beef"),
            Seed("builtin_tuna", "Yellowfin Tuna in Water", "Seafood", 120f, 116f, 25.5f, 0f, 0.8f, 0f, 0f, 247f, ProteinCategory.COMPLETE_ANIMAL, false, "res://food_tuna"),
            Seed("builtin_turkey_breast", "Turkey Breast (Roasted)", "Poultry", 150f, 135f, 30.1f, 0f, 1.0f, 0f, 0f, 63f, ProteinCategory.COMPLETE_ANIMAL, false, "res://food_turkey_breast"),
            Seed("builtin_cottage_cheese", "Cottage Cheese Low-Fat", "Dairy", 150f, 82f, 11.1f, 3.4f, 2.3f, 0f, 2.7f, 330f, ProteinCategory.DAIRY_WHEY, false, "res://food_cottage_cheese"),
            Seed("builtin_skyr", "Icelandic Skyr Plain", "Dairy", 170f, 63f, 11.0f, 4.0f, 0.2f, 0f, 3.5f, 38f, ProteinCategory.DAIRY_WHEY, false, "res://food_skyr"),
            Seed("builtin_casein", "Micellar Casein Protein", "Supplement", 33f, 360f, 76.0f, 9.0f, 1.5f, 1.0f, 2.0f, 200f, ProteinCategory.DAIRY_WHEY, false, "res://food_casein"),
            Seed("builtin_oats", "Rolled Oats (Dry)", "Whole Grain", 60f, 379f, 13.2f, 67.7f, 6.5f, 10.1f, 0.9f, 6f, ProteinCategory.PLANT_COMPLEMENT, true, "res://food_oats"),
            Seed("builtin_jasmine_rice", "Jasmine Rice (Cooked)", "Grain", 180f, 130f, 2.7f, 28.2f, 0.3f, 0.4f, 0.1f, 1f, ProteinCategory.LOW_PROTEIN, false, "res://food_jasmine_rice"),
            Seed("builtin_quinoa", "Quinoa (Cooked)", "Grain", 185f, 120f, 4.4f, 21.3f, 1.9f, 2.8f, 0.9f, 7f, ProteinCategory.PLANT_COMPLETE, false, "res://food_quinoa"),
            Seed("builtin_tofu", "Extra-Firm Tofu", "Plant Protein", 150f, 144f, 17.3f, 2.8f, 8.7f, 2.3f, 0.6f, 14f, ProteinCategory.PLANT_COMPLETE, false, "res://food_tofu"),
            Seed("builtin_edamame", "Edamame (Shelled)", "Plant Protein", 100f, 121f, 11.9f, 8.9f, 5.2f, 5.2f, 2.2f, 6f, ProteinCategory.PLANT_COMPLETE, false, "res://food_edamame"),
            Seed("builtin_lentils", "Lentils (Cooked)", "Legume", 180f, 116f, 9.0f, 20.1f, 0.4f, 7.9f, 1.8f, 2f, ProteinCategory.PLANT_COMPLEMENT, false, "res://food_lentils"),
            Seed("builtin_banana", "Banana (Medium)", "Produce", 118f, 89f, 1.1f, 22.8f, 0.3f, 2.6f, 12.2f, 1f, ProteinCategory.LOW_PROTEIN, false, "res://food_banana"),
            Seed("builtin_avocado", "Avocado (Hass)", "Produce", 75f, 160f, 2.0f, 8.5f, 14.7f, 6.7f, 0.7f, 7f, ProteinCategory.LOW_PROTEIN, false, "res://food_avocado"),
            Seed("builtin_peanut_butter", "Natural Peanut Butter", "Spread", 32f, 588f, 25.1f, 19.6f, 50.4f, 6.0f, 9.2f, 17f, ProteinCategory.PLANT_COMPLEMENT, false, "res://food_peanut_butter"),
            Seed("builtin_sweet_potato", "Sweet Potato (Baked)", "Produce", 150f, 90f, 2.0f, 20.7f, 0.2f, 3.3f, 6.5f, 36f, ProteinCategory.LOW_PROTEIN, false, "res://food_sweet_potato"),
            Seed("builtin_broccoli", "Broccoli (Steamed)", "Produce", 100f, 35f, 2.4f, 7.2f, 0.4f, 3.3f, 1.4f, 41f, ProteinCategory.LOW_PROTEIN, false, "res://food_broccoli"),
            Seed("builtin_collagen", "Collagen Peptides", "Supplement", 20f, 360f, 90.0f, 0f, 0f, 0f, 0f, 120f, ProteinCategory.COLLAGEN, false, "res://food_collagen"),
            Seed("builtin_whole_milk", "Whole Milk", "Dairy", 240f, 61f, 3.2f, 4.8f, 3.3f, 0f, 5.1f, 43f, ProteinCategory.DAIRY_WHEY, false, "res://food_whole_milk"),
            Seed("builtin_blueberries", "Blueberries (Fresh)", "Produce", 100f, 57f, 0.7f, 14.5f, 0.3f, 2.4f, 10.0f, 1f, ProteinCategory.LOW_PROTEIN, false, "res://food_blueberries")
        )

        return seeds.map { s ->
            val assessment = ProteinQualityScorer.assess(
                name = s.name,
                brand = s.brand,
                proteinPer100g = s.protein,
                kcalPer100g = s.kcal,
                explicitCategory = s.cat
            )
            FoodItemEntity(
                id = s.id,
                name = s.name,
                brand = s.brand,
                barcode = null,
                servingSizeG = s.serving,
                kcalPer100g = s.kcal,
                proteinPer100g = s.protein,
                carbsPer100g = s.carbs,
                fatPer100g = s.fat,
                fiberPer100g = s.fiber,
                sugarPer100g = s.sugar,
                sodiumMgPer100g = s.sodiumMg,
                source = FoodSource.BUILTIN.name,
                proteinQualityScore = assessment.score,
                pdcaas = assessment.pdcaas,
                diaas = assessment.diaas,
                leucinePer100g = assessment.leucinePer100g,
                proteinCategory = assessment.category.name,
                aminoProfileNote = assessment.note,
                imageUrl = s.imageRes,
                isFavorite = s.fav,
                isCachedOffline = true,
                lastUsedAt = 1000L
            )
        }
    }

    fun buildDefaultSupplements(): List<SupplementEntity> = listOf(
        SupplementEntity(name = "Creatine", dose = "5g", timing = "POST_WORKOUT", stockCount = 42, trackStock = false, colorHex = 0xFF93AE76, sortOrder = 0, iconType = "MEDICINE"),
        SupplementEntity(name = "Vitamin C", dose = "1 pill", timing = "MORNING", stockCount = 58, trackStock = false, colorHex = 0xFF93AE76, sortOrder = 1, iconType = "MEDICINE"),
        SupplementEntity(name = "Vitamin B", dose = "1 pill", timing = "MORNING", stockCount = 34, trackStock = false, colorHex = 0xFF93AE76, sortOrder = 2, iconType = "MEDICINE"),
        SupplementEntity(name = "Vitamin D, K", dose = "1 pill", timing = "WITH_MEAL", stockCount = 60, trackStock = false, colorHex = 0xFF93AE76, sortOrder = 3, iconType = "MEDICINE"),
        SupplementEntity(name = "Magnesium", dose = "400mg", timing = "EVENING", stockCount = 24, trackStock = false, colorHex = 0xFF93AE76, sortOrder = 4, iconType = "MEDICINE")
    )
}
